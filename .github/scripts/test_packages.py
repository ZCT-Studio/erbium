# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026-2027 ZCT Studio

import json
from pathlib import Path
import tempfile
import tomllib
import unittest
from unittest.mock import patch
import zipfile

from package_mod import BUKKIT_COMMON, COMMON, DESCRIPTORS, MANIFEST, entries, package
from release_plan import component_notes, make_plan, notes_for, plan
from publish_release import curseforge_versions, modrinth_retry_version, ordered_storefront, storefront_loaders


# Keep planner scenarios independent of the versions enabled for release.
MOD_LOADERS = ["fabric", "quilt", "forge", "neoforge"]
BUKKIT_LOADERS = ["bukkit", "spigot", "paper", "purpur", "folia"]
RELEASE_CATALOG = {
    "platformGroups": {"mod": MOD_LOADERS, "plugin": BUKKIT_LOADERS},
    "versions": {"26.1": ["mod", "plugin"], "26.2": ["mod", "plugin"]},
    "merges": [
        {"games": ["26.1", "26.2"], "loaders": ["mod"]},
        {"games": ["26.1", "26.2"], "loaders": ["plugin"]},
    ],
}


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
        original = self.root / "erbium-v1.0.0+forge1.21.9.jar"
        original_bytes = original.read_bytes()
        merged = package(self.root, self.root, ["1.21.10", "1.21.9"], ["forge"])
        self.assertEqual(merged.name, "erbium-v1.0.0+forgeMerged1.21.9.jar")
        self.assertEqual(original.read_bytes(), original_bytes)
        forge = tomllib.loads(entries(merged)[DESCRIPTORS["forge"]].decode())
        self.assertEqual(forge["dependencies"]["erbium"][0]["versionRange"], "[1.21.9],[1.21.10]")

    def test_conflicting_game_or_loader_bytes_are_rejected(self):
        self.create("26.2", "fabric")
        self.create("26.3", "fabric", variant=b"different")
        self.create("26.2", "forge", variant=b"different")
        with self.assertRaisesRegex(ValueError, "Cannot share fabric runtime"):
            package(self.root, self.root / "out", ["26.2", "26.3"], ["fabric"])
        with self.assertRaisesRegex(ValueError, "Loader implementations collide"):
            package(self.root, self.root / "out", ["26.2"], ["fabric", "forge"])
        self.assertFalse((self.root / "out").exists())

    def test_modrinth_retry_version_stays_within_api_length_limit(self):
        self.assertEqual(
            modrinth_retry_version("1.5.2-alpha.2", "universal1.21.9", "51963982204"),
            "1.5.2-alpha.2+u1.21.9.b3982204",
        )
        self.assertEqual(
            modrinth_retry_version("1.2.0", "bukkitMerged1.20", "12345678901"),
            "1.2.0+p1.20.b5678901",
        )
        for target in ("universal1.20", "universal1.21.9", "universal26.4", "bukkitMerged1.20"):
            self.assertLessEqual(len(modrinth_retry_version("1.5.2-alpha.2", target, "12345678901")), 32)

    def test_release_plan_uses_same_filename_and_exact_storefront_games(self):
        result = make_plan(RELEASE_CATALOG, "0.1.0-alpha.1", False, "")
        mod, plugin = result["jobs"]
        self.assertEqual(mod["assets"][0]["paths"], ["erbium-v0.1.0-alpha.1+universal26.1.jar"])
        self.assertEqual(storefront_loaders(mod), MOD_LOADERS)
        self.assertEqual(curseforge_versions(mod), ["26.1", "26.2", "Fabric", "Quilt", "Forge", "NeoForge", "Client", "Server"])
        self.assertEqual(plugin["assets"][0]["paths"], ["erbium-v0.1.0-alpha.1+bukkitMerged26.1.jar"])
        self.assertEqual(storefront_loaders(plugin), BUKKIT_LOADERS)
        self.assertEqual(curseforge_versions(plugin), ["26.1", "26.2"])
        self.assertCountEqual(
            [job["target"] for job, _, _ in ordered_storefront([(job, job["assets"][0], []) for job in result["jobs"]])],
            ["universal26.1", "bukkitMerged26.1"],
        )

    def test_release_notes_link_to_the_release_commit(self):
        notes = notes_for(
            "## [Unreleased / 未发布]\n\n## [1.0.0] - 2026-12-05\n\n- Example\n<br> 示例\n",
            "1.0.0", "https://github.example/team/erbium", "a" * 40,
        )
        self.assertIn(f"/blob/{'a' * 40}/CHANGELOG.md", notes)
        self.assertNotIn("Unreleased", notes)

    def test_default_release_uses_merges_with_multi_version_storefront_metadata(self):
        catalog = RELEASE_CATALOG
        changelog = "## [0.1.0-alpha.1]\n\n- Alpha\n<br> 内测\n"
        prev = {"mod": {"version": "0.0.1", "overrides": {}}}
        current = {"mod": {"version": "0.1.0-alpha.1", "overrides": {}}}

        rel = plan(current, catalog, prev, "", [";lists/version.json5"], changelog)
        self.assertTrue(rel["should_release"])
        self.assertCountEqual([job["target"] for job in rel["jobs"]], ["universal26.1", "bukkitMerged26.1"])
        self.assertTrue(rel["tags"]["components"][0]["prerelease"])
        self.assertTrue(rel["tags"]["time"])

    def test_only_changed_component_builds(self):
        catalog = RELEASE_CATALOG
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
        self.assertEqual({asset["release_component"] for job in forced["jobs"] for asset in job["assets"]}, {"mod", "plugin"})

    def test_targeted_release_retry_only_creates_missing_tag(self):
        versions = {"mod": {"version": "1.4.2+christmas"}, "plugin": {"version": "1.2.0"}}
        message = "[force-release] [release-target-universal26.1]"
        notes = "## [1.4.2+christmas]\n\n- Release\n<br> 发布\n"
        with patch("release_plan.git", return_value="") as git:
            retry = plan(versions, RELEASE_CATALOG, versions, message, [], notes)
            self.assertEqual([j["target"] for j in retry["build_jobs"]], ["universal26.1"])
            self.assertEqual([t["tag"] for t in retry["tags"]["components"]], ["MOD/v1.4.2+christmas"])
            git.return_value = "MOD/v1.4.2+christmas\n"
            self.assertEqual(plan(versions, RELEASE_CATALOG, versions, message, [], notes)["tags"]["components"], [])

            # Untargeted [force-release] [only-github] [no-targets-bukkit] should also create missing MOD tag
            git.return_value = ""
            untargeted = plan(versions, RELEASE_CATALOG, versions, "[force-release] [only-github] [no-targets-bukkit]", [], notes)
            self.assertEqual([t["tag"] for t in untargeted["tags"]["components"]], ["MOD/v1.4.2+christmas"])
            self.assertTrue(untargeted["github_release"])
            self.assertEqual(untargeted["storefronts"], [])

    def test_unmerged_mod_series_uses_one_build_and_all_storefront_versions(self):
        catalog = {
            "platformGroups": {"mod": MOD_LOADERS},
            "versions": {game: ["mod"] for game in ("26.1", "26.1.1", "26.1.2")},
            "merges": [{"games": ["26.1", "26.1.1", "26.1.2"], "loaders": ["mod"]}],
        }
        versions = {"mod": {"version": "1.0.0", "overrides": {}}}
        previous = {"mod": {"version": "0.9.0", "overrides": {}}}
        result = plan(versions, catalog, previous, "[no-merge-jars]", [";lists/version.json5"],
                      "## [1.0.0]\n\n- Release\n<br> 发布\n")
        self.assertCountEqual([job["target"] for job in result["build_jobs"]],
                              ["fabric26.1", "forge26.1", "neoforge26.1"])
        for job in result["build_jobs"]:
            self.assertEqual(job["game_list"], "26.1")
            self.assertEqual(job["games"], ["26.1", "26.1.1", "26.1.2"])
            storefront_loaders(job)

    def test_no_merge_jars_splits_release_into_individual_targets(self):
        catalog = RELEASE_CATALOG
        changelog = "## [0.1.0-alpha.1]\n\n- Alpha\n<br> 内测\n"
        prev = {"mod": {"version": "0.0.1", "overrides": {}}}
        current = {"mod": {"version": "0.1.0-alpha.1", "overrides": {}}}

        split = plan(current, catalog, prev, "[no-merge-jars]", [";lists/version.json5"], changelog)
        self.assertTrue(split["should_release"])
        self.assertCountEqual(
            [job["target"] for job in split["jobs"]],
            [f"{loader}{game}" for loader in ("fabric", "forge", "neoforge", "bukkit") for game in ("26.1", "26.2")],
        )
        for job in split["jobs"]:
            self.assertEqual(len(job["games"]), 1)
            storefront_loaders(job)

        narrow = plan(current, catalog, prev, "[force-release] [no-targets-bukkit]", [], changelog)
        self.assertEqual(
            [j["target"] for j in narrow["jobs"]],
            ["universal26.1"],
        )


class ChangelogScopeTest(unittest.TestCase):
    def test_bilingual_entries_and_references_are_filtered_together(self):
        notes = """### Added / 新增

- Client shortcuts. [Issue#1]
<br> 客户端快捷键。
- [#API] Shared shortcuts. [PR#2]
<br> 共用快捷键。

### Fixed / 修复

- [#Bukkit] Plugin synchronization. [Issue#3]
<br> 插件同步。

[Issue#1]: https://example.test/issues/1
[PR#2]: https://example.test/pull/2
[Issue#3]: https://example.test/issues/3
"""
        mod = component_notes(notes, plugin=False)
        plugin = component_notes(notes, plugin=True)
        for selected in (mod, plugin):
            self.assertIn("<br> 共用快捷键。", selected)
            self.assertIn("[PR#2]:", selected)
        self.assertIn("<br> 客户端快捷键。", mod)
        self.assertNotIn("### Fixed", mod)
        self.assertNotIn("[Issue#3]", mod)
        self.assertIn("<br> 插件同步。", plugin)
        self.assertIn("[Issue#3]:", plugin)
        self.assertNotIn("[Issue#1]", plugin)
