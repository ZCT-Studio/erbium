# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026 ZCT Studio

import json
from pathlib import Path
import tempfile
import tomllib
import unittest
import zipfile

from package_mod import BUKKIT_COMMON, COMMON, DESCRIPTORS, MANIFEST, entries, package
from release_plan import make_plan, notes_for, plan, read_catalog
from publish_release import curseforge_versions, ordered_storefront, storefront_loaders


class PackageTests(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.addCleanup(self.folder.cleanup)
        self.root = Path(self.folder.name)

    def create(self, game, loader, *, variant=b"same"):
        with zipfile.ZipFile(self.root / f"erbium-v1.0.0+{loader}{game}.jar", "w") as jar:
            for filename in (BUKKIT_COMMON if loader == "bukkit" else COMMON):
                jar.writestr(filename, variant)
            jar.writestr(MANIFEST, "Manifest-Version: 1.0\n")
            if loader == "bukkit":
                descriptor = (
                    "name: Erbium\n"
                    "main: io.github.zct_studio.erbium.bukkit.ErbiumPlugin\n"
                    "version: '1.0.0'\n"
                    "api-version: '1.20'\n"
                    "folia-supported: true\n"
                )
            elif loader == "fabric":
                descriptor = json.dumps({"id": "erbium", "version": "1.0.0",
                    "depends": {"minecraft": [game], "fabricloader": ">=0.19.5"}})
            else:
                descriptor = (
                    '[[mods]]\nmodId="erbium"\nversion="1.0.0"\n'
                    f'[[dependencies.erbium]]\nmodId="minecraft"\nversionRange="[{game}]"\n'
                    f'[[dependencies.erbium]]\nmodId="{loader}"\nversionRange="[1.0.0,)"\n'
                )
            jar.writestr(DESCRIPTORS[loader], descriptor)

    def test_exact_game_array_and_union_are_deterministic(self):
        mod_loaders = [loader for loader in DESCRIPTORS if loader != "bukkit"]
        for game in ("26.3", "26.5"):
            for loader in mod_loaders:
                self.create(game, loader)
        built = package(self.root, self.root / "out", ["26.5", "26.3"], mod_loaders)
        archive = entries(built)
        self.assertEqual(json.loads(archive["fabric.mod.json"])["depends"]["minecraft"], ["26.3", "26.5"])
        forge = tomllib.loads(archive[DESCRIPTORS["forge"]].decode())
        self.assertEqual(forge["dependencies"]["erbium"][0]["versionRange"], "[26.3],[26.5]")
        self.assertIn(b"MixinConfigs: erbium.mixins.json", archive[MANIFEST])
        second = package(self.root, self.root / "again", ["26.3", "26.5"], list(reversed(mod_loaders)))
        self.assertEqual(built.read_bytes(), second.read_bytes())

    def test_latest_package_opens_at_lowest_version(self):
        mod_loaders = [loader for loader in DESCRIPTORS if loader != "bukkit"]
        for game in ("26.2", "26.3"):
            for loader in mod_loaders:
                self.create(game, loader)
        built = package(self.root, self.root / "out", ["26.3", "26.2"], mod_loaders, latest="26.3")
        archive = entries(built)
        self.assertTrue(built.name.endswith("+universal26.2.jar"))
        self.assertEqual(json.loads(archive["fabric.mod.json"])["depends"]["minecraft"], ">=26.2")
        for loader in ("forge", "neoforge"):
            metadata = tomllib.loads(archive[DESCRIPTORS[loader]].decode())
            self.assertEqual(metadata["dependencies"]["erbium"][0]["versionRange"], "[26.2,)")
        historical = package(self.root, self.root / "historical", ["26.2", "26.3"], mod_loaders, latest="26.4")
        self.assertEqual(json.loads(entries(historical)["fabric.mod.json"])["depends"]["minecraft"], ["26.2", "26.3"])

    def test_bukkit_family_package_merges_all_games_and_rejects_mod_mixing(self):
        for game in ("1.20", "1.21.1", "26.3"):
            self.create(game, "bukkit")
        built = package(self.root, self.root / "plugin", ["26.3", "1.20", "1.21.1"], ["bukkit"], latest="26.3")
        self.assertEqual(built.name, "erbium-v1.0.0+bukkitMerged1.20.jar")
        archive = entries(built)
        self.assertIn(b"folia-supported: true", archive["plugin.yml"])
        self.assertNotIn(b"MixinConfigs", archive[MANIFEST])
        self.create("1.20", "fabric")
        with self.assertRaisesRegex(ValueError, "Cannot combine Bukkit plugin with mod loaders"):
            package(self.root, self.root / "bad", ["1.20"], ["bukkit", "fabric"])

    def test_single_loader_range_preserves_the_lowest_version_input(self):
        self.create("1.21.9", "forge")
        self.create("1.21.10", "forge")
        original = self.root / "erbium-v1.0.0+forge1.21.9.jar"
        original_bytes = original.read_bytes()
        merged = package(self.root, self.root, ["1.21.10", "1.21.9"], ["forge"])
        self.assertEqual(merged.name, "erbium-v1.0.0+forgeMerged1.21.9.jar")
        self.assertEqual(original.read_bytes(), original_bytes)

    def test_conflicting_game_or_loader_bytes_are_rejected(self):
        self.create("26.2", "fabric")
        self.create("26.3", "fabric", variant=b"different")
        self.create("26.2", "forge", variant=b"different")
        with self.assertRaisesRegex(ValueError, "Cannot share fabric runtime"):
            package(self.root, self.root / "out", ["26.2", "26.3"], ["fabric"])
        with self.assertRaisesRegex(ValueError, "Loader implementations collide"):
            package(self.root, self.root / "out", ["26.2"], ["fabric", "forge"])
        self.assertFalse((self.root / "out").exists())

    def test_release_plan_uses_same_filename_and_exact_storefront_games(self):
        catalog = read_catalog(";lists/release.json5")
        plan = make_plan(catalog, "0.1.0-alpha.1", False, "")
        job = next(job for job in plan["jobs"] if job["loader"] == "universal" and "26.3" in job["games"])
        self.assertEqual(job["assets"][0]["paths"], ["erbium-v0.1.0-alpha.1+universal26.1.jar"])
        self.assertEqual(storefront_loaders(job), ["fabric", "quilt", "forge", "neoforge"])
        self.assertEqual(curseforge_versions(job), ["26.1", "26.1.1", "26.1.2", "26.2", "26.3", "Fabric", "Quilt", "Forge", "NeoForge", "Client", "Server"])

        bukkit_job = next(job for job in plan["jobs"] if job["loader"] == "bukkit")
        self.assertEqual(bukkit_job["target"], "bukkitMerged1.20")
        self.assertEqual(bukkit_job["build_loaders"], "bukkit")
        self.assertEqual(bukkit_job["assets"][0]["paths"], ["erbium-v0.1.0-alpha.1+bukkitMerged1.20.jar"])
        self.assertEqual(storefront_loaders(bukkit_job), ["bukkit", "spigot", "paper", "purpur", "folia"])
        self.assertIn("1.20", bukkit_job["games"])
        self.assertIn("26.4", bukkit_job["games"])
        self.assertNotIn("26.4", job["games"])
        new_mod_job = next(job for job in plan["jobs"] if job["target"] == "universal26.4")
        self.assertEqual(new_mod_job["games"], ["26.4"])
        self.assertEqual(new_mod_job["assets"][0]["paths"], ["erbium-v0.1.0-alpha.1+universal26.4.jar"])
        self.assertEqual(storefront_loaders(new_mod_job), ["fabric", "quilt", "forge", "neoforge"])
        self.assertEqual(curseforge_versions(new_mod_job), ["26.4", "Fabric", "Quilt", "Forge", "NeoForge", "Client", "Server"])
        ordered = ordered_storefront([(entry, entry["assets"][0], []) for entry in plan["jobs"]])
        self.assertEqual(len(ordered), len(plan["jobs"]))

    def test_release_notes_link_to_the_release_commit(self):
        notes = notes_for(
            "## [Unreleased / 未发布]\n\n## [1.0.0] - 2026-12-05\n\n- Example\n<br> 示例\n",
            "1.0.0", "https://github.example/team/erbium", "a" * 40,
        )
        self.assertIn(f"/blob/{'a' * 40}/CHANGELOG.md", notes)
        self.assertNotIn("Unreleased", notes)

    def test_default_release_uses_merges_with_multi_version_storefront_metadata(self):
        catalog = read_catalog(";lists/release.json5")
        changelog = "## [0.1.0-alpha.1]\n\n- Alpha\n<br> 内测\n"
        prev = {"mod": {"version": "0.0.1", "overrides": {}}}
        current = {"mod": {"version": "0.1.0-alpha.1", "overrides": {}}}

        rel = plan(current, catalog, prev, "", [";lists/version.json5"], changelog)
        self.assertTrue(rel["should_release"])
        self.assertEqual(
            [j["target"] for j in rel["jobs"]],
            ["universal1.20", "universal1.21", "universal1.21.9", "universal26.1", "universal26.4", "bukkitMerged1.20"],
        )
        self.assertTrue(rel["tags"]["components"][0]["prerelease"])
        self.assertTrue(rel["tags"]["time"])
        # Third-party platforms receive all Minecraft versions in each merge group.
        u26 = next(j for j in rel["jobs"] if j["target"] == "universal26.1")
        self.assertEqual(u26["games"], ["26.1", "26.1.1", "26.1.2", "26.2", "26.3"])
        self.assertEqual(
            curseforge_versions(u26),
            ["26.1", "26.1.1", "26.1.2", "26.2", "26.3", "Fabric", "Quilt", "Forge", "NeoForge", "Client", "Server"],
        )
        bukkit = next(j for j in rel["jobs"] if j["target"] == "bukkitMerged1.20")
        self.assertEqual(len(bukkit["games"]), 13)
        self.assertEqual(storefront_loaders(bukkit), ["bukkit", "spigot", "paper", "purpur", "folia"])
        self.assertEqual(curseforge_versions(bukkit), bukkit["games"])

    def test_only_changed_component_builds(self):
        catalog = read_catalog(";lists/release.json5")
        previous = {"mod": {"version": "1.0.0"}, "plugin": {"version": "2.0.0"}}
        for changed, version in (("mod", "1.0.1"), ("plugin", "2.0.1")):
            current = dict(previous, **{changed: {"version": version}})
            result = plan(current, catalog, previous, "[build-all]", [";lists/version.json5"])
            self.assertTrue(result["build_jobs"])
            self.assertEqual({job["assets"][0]["release_component"] for job in result["build_jobs"]}, {changed})
            self.assertEqual({job["assets"][0]["version"] for job in result["build_jobs"]}, {version})
        unchanged = plan(previous, catalog, previous, "[build-all]", ["build.gradle.kts"])
        self.assertFalse(unchanged["should_build"])
        forced = plan(previous, catalog, previous, "[force-release]", [], "## [1.0.0]\n\n- Release\n<br> 发布\n")
        self.assertTrue(forced["should_build"])
        self.assertTrue(forced["should_release"])
        self.assertEqual(len(forced["jobs"]), 6)

    def test_no_merge_jars_splits_release_into_individual_targets(self):
        catalog = read_catalog(";lists/release.json5")
        changelog = "## [0.1.0-alpha.1]\n\n- Alpha\n<br> 内测\n"
        prev = {"mod": {"version": "0.0.1", "overrides": {}}}
        current = {"mod": {"version": "0.1.0-alpha.1", "overrides": {}}}

        split = plan(current, catalog, prev, "[no-merge-jars]", [";lists/version.json5"], changelog)
        self.assertTrue(split["should_release"])
        targets = [j["target"] for j in split["jobs"]]
        self.assertEqual(len(targets), 50)
        self.assertIn("fabric1.20", targets)
        self.assertIn("forge1.20", targets)
        self.assertIn("bukkit1.20", targets)
        self.assertIn("neoforge26.3", targets)
        for loader in ("fabric", "forge", "neoforge", "bukkit"):
            self.assertIn(f"{loader}26.4", targets)
        for job in split["jobs"]:
            self.assertEqual(len(job["games"]), 1)
            storefront_loaders(job)

        narrow = plan(current, catalog, prev, "[force-release] [no-targets-bukkit]", [], changelog)
        self.assertEqual(
            [j["target"] for j in narrow["jobs"]],
            ["universal1.20", "universal1.21", "universal1.21.9", "universal26.1", "universal26.4"],
        )
