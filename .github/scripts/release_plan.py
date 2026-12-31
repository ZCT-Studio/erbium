# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026-2027 ZCT Studio

"""Resolve the CI build matrix and release plan from ;lists/ catalogs (merges by default, or per-target with [no-merge-jars])."""

import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys

from package_mod import BASE_GAME, ARTIFACT_PREFIX, package_target, version_key


FML_LOADERS = ("forge", "neoforge")
BUKKIT_PLATFORMS = {"bukkit", "spigot", "paper", "purpur", "folia"}
SUPPORTED_PLATFORMS = {"fabric", "quilt", "forge", "neoforge", *BUKKIT_PLATFORMS}
TAG_PREFIXES = {"mod": "MOD", "plugin": "PLUGIN"}
SEMVER = re.compile(
    r"(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)"
    r"(?:-[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?"
    r"(?:\+[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?"
)
SECTION = re.compile(r"^## \[([^\]]+)\].*$", re.MULTILINE)


def git(*args, missing=False):
    result = subprocess.run(["git", *args], text=True, encoding="utf-8", capture_output=True)
    if result.returncode and not missing:
        raise ValueError(result.stderr.strip())
    return result.stdout if not result.returncode else None


def read_catalog(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def channel(value):
    match = re.search(r"-(snapshot|alpha|beta|rc)", value.split("+", 1)[0], re.IGNORECASE)
    return match[1].lower() if match else "release"


def is_prerelease(value):
    return channel(value) in {"snapshot", "alpha", "beta", "rc"}


def resolve_version(component, rule, platform, game):
    overrides = rule.get("overrides", {})
    keys = [platform + game, platform]
    if platform == "quilt":
        keys.extend(("fabric" + game, "fabric"))
    elif platform in BUKKIT_PLATFORMS and platform != "bukkit":
        keys.extend(("bukkit" + game, "bukkit"))
    keys.append(game)
    version = next((overrides[key] for key in keys if key in overrides), rule["version"])
    if not isinstance(version, str) or not SEMVER.fullmatch(version):
        raise ValueError(f"Invalid {component} version for {platform}{game}: {version!r}")
    return version


def expand_loaders(catalog, names, parents=()):
    result = []
    for name in names:
        if name in parents:
            raise ValueError(f"Platform group cycle: {parents + (name,)}")
        if name in catalog["platformGroups"]:
            result.extend(expand_loaders(catalog, catalog["platformGroups"][name], parents + (name,)))
        elif name in SUPPORTED_PLATFORMS:
            result.append(name)
        else:
            raise ValueError(f"Unknown loader or platform: {name}")
    if len(set(result)) != len(result):
        raise ValueError(f"Duplicate platform in {names}")
    return result


def targets(catalog):
    selected = []
    seen = set()
    for game, values in catalog["versions"].items():
        if not re.fullmatch(r"\d+(?:\.\d+)+", game):
            raise ValueError(f"Invalid game version: {game}")
        if not isinstance(values, list):
            raise ValueError(f"Version entry for {game} must be a list of loaders or platform groups")
        for platform in expand_loaders(catalog, values):
            key = (game, platform)
            if key in seen:
                raise ValueError(f"Repeated release target: {platform}{game}")
            seen.add(key)
            selected.append(key)
    return selected


def code_changed(paths):
    for path in paths:
        if path in ("build.gradle.kts", "settings.gradle.kts", "gradle.properties", "gradlew", "gradlew.bat",
                    "LICENSE.md", ".github/workflows/release.yml"):
            return True
        if path.startswith(".github/scripts/") and Path(path).suffix in {".py", ".ps1", ".sh"}:
            return True
        if (path.startswith(";lists/") and Path(path).suffix == ".json5"
                and path not in (";lists/version.json5", ";lists/release.json5")):
            return True
        if path.startswith(("gradle/", "app/", "api/", "compats/", "engine/", "platforms/", "build-logic/")):
            if Path(path).suffix in {".java", ".kt", ".kts", ".toml", ".xml", ".json", ".json5", ".yml", ".yaml",
                                     ".lockfile", ".properties", ".jar", ".png"} or "/META-INF/services/" in path:
                return True
    return False


def changelogs(markdown):
    sections = list(SECTION.finditer(markdown))
    return {match[1]: markdown[match.end():sections[i + 1].start() if i + 1 < len(sections) else None].strip()
            for i, match in enumerate(sections)}


def unreleased_changelog(notes_map):
    for heading, body in notes_map.items():
        if heading.split("/", 1)[0].strip().lower() == "unreleased":
            return body.strip()
    return ""


def notes_for(markdown, version, repository, sha):
    notes_map = changelogs(markdown)
    ver_channel = channel(version)
    notes = unreleased_changelog(notes_map) if ver_channel == "snapshot" else notes_map.get(version, "").strip()
    if not notes:
        raise ValueError(f"Missing CHANGELOG.md entry for {version}")
    if "[TODO]" in notes:
        raise ValueError(f"Complete the bilingual changelog for {version} before publishing")
    link = f"{repository}/blob/{sha}/CHANGELOG.md"
    return notes + f"\n\n[Full changelog / 完整更新日志]({link})\n"


def component_notes(notes, *, plugin):
    """Select whole bilingual entries and retain their reference definitions."""
    definition = re.compile(r"(?m)^\[([^\]\n]+)\]:[^\n]*$")
    references = {match[1]: match[0] for match in definition.finditer(notes)}
    notes = definition.sub("", notes)
    chunks = re.split(r"(?m)^### (.+)$", notes)
    sections = []

    def select(text):
        entries = re.split(r"(?m)(?=^- )", text)
        selected = []
        for entry in entries:
            if not entry.startswith("- "):
                if not plugin and entry.strip():
                    selected.append(entry.strip())
                continue
            title = entry.splitlines()[0]
            shared = "[#API]" in title
            bukkit = "[#Bukkit]" in title
            if shared or plugin == bukkit:
                selected.append(entry.strip())
        return "\n".join(selected)

    if intro := select(chunks[0]):
        sections.append(intro)
    for heading, text in zip(chunks[1::2], chunks[2::2]):
        if entries := select(text):
            sections.append(f"### {heading}\n\n{entries}")
    body = "\n\n".join(sections)
    used_references = [line for label, line in references.items() if f"[{label}]" in body]
    return "\n\n".join(filter(None, (body, "\n".join(used_references))))


def resolve_notes(notes_map, version, *, build_only, require_notes, flags, plugin=False):
    ver_channel = channel(version)
    asset_notes = unreleased_changelog(notes_map) if ver_channel == "snapshot" else notes_map.get(version, "").strip()
    has_notes = bool(asset_notes)
    asset_notes = component_notes(asset_notes, plugin=plugin)
    if not build_only:
        if not asset_notes:
            if not has_notes and require_notes and "no-changelog" not in flags:
                if ver_channel == "snapshot":
                    raise SystemExit(
                        f"No Unreleased changelog entry for snapshot version {version} in CHANGELOG.md; "
                        "add an Unreleased section or use [no-changelog]"
                    )
                raise SystemExit(
                    f"No changelog entry for version {version} in CHANGELOG.md; "
                    "add a section or use [no-changelog]"
                )
            asset_notes = "_No changelog for this release_\n\n_本次发布未找到更新日志_"
        elif require_notes and "no-changelog" not in flags and "[TODO]" in asset_notes:
            raise SystemExit(
                f"Incomplete bilingual changelog ([TODO]) for version {version} in CHANGELOG.md; "
                "complete translations or use [no-changelog]"
            )
    return asset_notes


def commit_flags(message):
    return {flag.lower() for flag in re.findall(
        r"\[(force-release|force-relaese|build-all|no-merge-jars|"
        r"no-changelog|no-release|no-build|no-modrinth|no-curseforge|no-github|"
        r"only-modrinth|only-curseforge|only-github)\]",
        message, re.IGNORECASE)}


def release_target_flags(message):
    return {target.lower() for target in re.findall(r"\[release-target-([a-z0-9._-]+)\]", message, re.IGNORECASE)}


def build_target_flags(message):
    return {target.lower() for target in re.findall(r"\[build-target-([a-z0-9._-]+)\]", message, re.IGNORECASE)}


def excluded_loader_flags(message):
    raw = {loader.lower() for loader in re.findall(r"\[no-targets-([a-z0-9_-]+)\]", message, re.IGNORECASE)}
    expanded = set(raw)
    if "fml" in raw:
        expanded.update(FML_LOADERS)
    if "bukkit" in raw:
        expanded.update(BUKKIT_PLATFORMS)
    return expanded


def requests_forced_release(flags):
    return bool(flags & {"force-release", "force-relaese"})


def build_merge_units(catalog, declared):
    units = []
    covered = set()
    for item in catalog["merges"]:
        games = sorted(item["games"], key=version_key)
        platforms = expand_loaders(catalog, item["loaders"])
        if "quilt" in platforms and "fabric" not in platforms:
            raise ValueError("A Quilt package uses the Fabric artifact")
        loaders = list(dict.fromkeys(
            "bukkit" if loader in BUKKIT_PLATFORMS else loader
            for loader in platforms if loader != "quilt"
        ))
        if "bukkit" in loaders and len(loaders) > 1:
            raise ValueError(f"Cannot combine Bukkit plugin with mod loaders: {platforms}")
        loader, target = package_target(games, loaders)
        coordinates = {(game, platform) for game in games for platform in platforms}
        if covered & coordinates:
            raise ValueError(f"Overlapping release merges: {covered & coordinates}")
        covered |= coordinates
        missing = coordinates - declared
        if missing:
            raise ValueError(f"Release merges reference undeclared targets: {missing}")
        units.append((games, platforms, loaders, loader, target))
    if not units or covered != declared:
        raise ValueError(f"Release merges differ from the declared matrix: {covered ^ declared}")
    return units


def build_unmerged_units(catalog):
    units = {}
    for game in sorted(catalog["versions"], key=version_key):
        platforms = expand_loaders(catalog, catalog["versions"][game])
        grouped = {}
        for platform in platforms:
            build_loader = "fabric" if platform == "quilt" else "bukkit" if platform in BUKKIT_PLATFORMS else platform
            grouped.setdefault(build_loader, []).append(platform)
        if "quilt" in grouped.get("fabric", []) and "fabric" not in grouped.get("fabric", []):
            raise ValueError(f"A Quilt target on {game} requires Fabric")
        for build_loader, member_platforms in grouped.items():
            base = game if build_loader == "bukkit" else BASE_GAME.get(game, game)
            loader, target = package_target([base], [build_loader])
            unit = units.setdefault(target, ([], member_platforms, [build_loader], loader, target))
            if unit[1] != member_platforms:
                raise ValueError(f"Different platforms in compatibility series for {target}")
            unit[0].append(game)
    return list(units.values())


def plan(current, catalog, previous, message, changed, markdown="", *, build_only=False, force_build=False):
    selected = targets(catalog)
    declared = set(selected)
    # Always validate catalog["merges"] even when [no-merge-jars] is requested.
    merge_units = build_merge_units(catalog, declared)
    flags = commit_flags(message)
    no_merge_jars = "no-merge-jars" in flags
    units = build_unmerged_units(catalog) if no_merge_jars else merge_units

    release_targets = release_target_flags(message)
    build_targets = build_target_flags(message)
    excluded_loaders = excluded_loader_flags(message)
    force_release = requests_forced_release(flags)
    build_all = "build-all" in flags
    if (build_all or (build_targets and not release_targets and not force_release)) and "no-build" not in flags:
        force_build = True
    catalog_changed = any(path in (";lists/version.json5", ";lists/release.json5") for path in changed)
    all_destinations = ("modrinth", "curseforge", "github")
    only_destinations = {name for name in all_destinations if f"only-{name}" in flags}
    allowed_destinations = only_destinations if only_destinations else set(all_destinations)
    allowed_destinations = {name for name in allowed_destinations if f"no-{name}" not in flags}
    storefronts = [name for name in ("modrinth", "curseforge") if name in allowed_destinations]
    github_release = "github" in allowed_destinations
    allow_release = (
        (bool(storefronts) or github_release)
        and not build_only
        and not force_build
        and "no-release" not in flags
        and (catalog_changed or force_release)
    )
    notes_map = changelogs(markdown)

    def make_job(games, platforms, loaders, loader, target, version, job_build_only, require_notes=False):
        asset_notes = resolve_notes(notes_map, current["mod"]["version"] if loader == "bukkit" else version, build_only=job_build_only,
                                    require_notes=require_notes, flags=flags, plugin=loader == "bukkit")
        return {
            "game": games[0],
            "games": games,
            "platforms": platforms,
            "loader": loader,
            "build_loaders": ",".join(loaders),
            "game_list": games[0] if no_merge_jars else ",".join(games),
            "target": target,
            "versions": {"mod": version},
            "assets": [{
                "component": "mod",
                "release_component": "plugin" if loader == "bukkit" else "mod",
                "version": version,
                "notes": asset_notes,
                "channel": channel(version),
                "paths": [f"{ARTIFACT_PREFIX}-v{version}+{target}.jar"],
            }],
            "build_only": job_build_only,
        }

    build_jobs = {}
    release_jobs = []
    if force_build or "no-build" not in flags:
        for games, platforms, loaders, loader, target in units:
            component = "plugin" if loader == "bukkit" else "mod"
            rule = current.get(component, current["mod"])
            resolved_versions = {
                resolve_version(component, rule, platform, game)
                for game in games for platform in platforms
            }
            if len(resolved_versions) != 1:
                raise ValueError(f"Cannot merge {target}: resolved mod versions differ ({sorted(resolved_versions)})")
            version = next(iter(resolved_versions))
            old_rule = previous.get(component, previous.get("mod")) if previous else None
            version_changed = old_rule is None or any(
                resolve_version(component, old_rule, platform, game) != version
                for game in games for platform in platforms
            )
            if not version_changed and not force_release:
                continue
            if build_targets:
                requested = "no-build" not in flags and target.lower() in build_targets
                automatic = False
            else:
                requested = "no-build" not in flags and build_all
                automatic = not build_all and not release_targets

            if requested or (automatic and (version_changed or force_release)):
                build_jobs[target] = make_job(games, platforms, loaders, loader, target, version, True)

            loader_excluded = loader in excluded_loaders or any(p in excluded_loaders for p in platforms)
            if loader_excluded:
                continue
            if release_targets and target.lower() not in release_targets:
                continue
            if not allow_release:
                continue
            if version_changed or force_release:
                release_job = make_job(games, platforms, loaders, loader, target, version, False, require_notes=True)
                release_jobs.append(release_job)
                build_jobs[target] = make_job(games, platforms, loaders, loader, target, version, False)

    component_tags = []
    for component in ("mod", "plugin"):
        jobs = [job for job in release_jobs if job["assets"][0]["release_component"] == component]
        if not jobs:
            continue
        current_ver = current.get(component, current["mod"])["version"]
        if not isinstance(current_ver, str) or not SEMVER.fullmatch(current_ver):
            raise ValueError(f"Invalid {component} version: {current_ver!r}")
        old_rule = previous.get(component, previous.get("mod")) if previous else None
        tag = f"{TAG_PREFIXES[component]}/v{current_ver}"
        if old_rule and old_rule["version"] == current_ver:
            # A failed build can leave the version committed without a published tag.
            if not force_release or git("tag", "--list", tag).strip():
                continue
        component_tags.append({
            "component": component,
            "version": current_ver,
            "tag": tag,
            "channel": channel(current_ver),
            "prerelease": is_prerelease(current_ver),
            "notes": jobs[0]["assets"][0]["notes"],
        })

    return {
        "jobs": release_jobs,
        "storefronts": storefronts,
        "github_release": github_release,
        "tags": {
            "time": bool(release_jobs),
            "components": component_tags,
        },
        "build_jobs": list(build_jobs.values()),
        "should_build": bool(build_jobs),
        "should_release": bool(release_jobs),
        "force_release": force_release and bool(release_jobs),
    }


def make_plan(catalog, version, release, notes):
    """Compatibility helper for direct unit tests."""
    current = {"mod": {"version": version, "overrides": {}}}
    message = "[force-release]" if release else "[build-all]"
    markdown = f"## [{version}]\n\n{notes}\n" if notes else ""
    result = plan(current, catalog, None, message, [";lists/version.json5"], markdown,
                  build_only=not release, force_build=not release)
    if not release:
        result["jobs"] = result["build_jobs"]
    return result


def previous_catalog(base):
    if not base or not re.fullmatch(r"[0-9a-f]{40}", base) or base == "0" * 40:
        return None
    old_versions = git("show", f"{base}:;lists/version.json5", missing=True)
    return json.loads(old_versions) if old_versions else None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default="")
    parser.add_argument("--build-only", action="store_true")
    parser.add_argument("--force-build", action="store_true", help="Build targets without publishing")
    parser.add_argument("--output", type=Path, default=Path("release-plan.json"))
    args = parser.parse_args()

    base = args.base
    force_build = args.force_build
    message = "" if force_build else (git("log", "-1", "--format=%B", missing=True) or "")
    available = bool(base and git("rev-parse", "--verify", base + "^{commit}", missing=True))
    if not force_build and not available:
        if not args.build_only and requests_forced_release(commit_flags(message)):
            print("Comparison commit unavailable. Planning the explicitly requested release.", file=sys.stderr)
        else:
            print("Comparison commit unavailable. Building targets without publishing.", file=sys.stderr)
            force_build = True
    build_only = args.build_only or force_build
    changed = git("diff", "--name-only", "-z", base, "HEAD").split("\0") if available else []
    old = previous_catalog(base) if available else None
    try:
        markdown = Path("CHANGELOG.md").read_text(encoding="utf-8")
    except FileNotFoundError:
        markdown = ""

    result = plan(
        read_catalog(";lists/version.json5"),
        read_catalog(";lists/release.json5"),
        old,
        message,
        changed,
        markdown,
        build_only=build_only,
        force_build=force_build,
    )
    if result["should_release"]:
        server = os.environ.get("GITHUB_SERVER_URL", "https://github.com").rstrip("/")
        repository = os.environ.get("GITHUB_REPOSITORY", "ZCT-Studio/erbium")
        commit = (git("rev-parse", "HEAD", missing=True) or "").strip()
        footer = (
            "\n\n---\n\nFull changelog / 完整更新日志:\n\n"
            f"[CHANGELOG.md]({server}/{repository}/blob/{commit}/CHANGELOG.md)\n"
        )
        for job in result["jobs"]:
            for asset in job["assets"]:
                asset["notes"] += footer
        for entry in result["tags"]["components"]:
            entry["notes"] += footer

    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if output := os.environ.get("GITHUB_OUTPUT"):
        with Path(output).open("a", encoding="utf-8") as stream:
            print("has_jobs=" + str(bool(result["jobs"])).lower(), file=stream)
            print("should_build=" + str(result["should_build"]).lower(), file=stream)
            print("should_release=" + str(result["should_release"]).lower(), file=stream)
            matrix = [{"target": job["target"], "games": job["game_list"], "loaders": job["build_loaders"]}
                      for job in result["jobs"]]
            build_matrix = [{"target": job["target"], "games": job["game_list"], "loaders": job["build_loaders"]}
                            for job in result["build_jobs"]]
            print("matrix=" + json.dumps({"include": matrix}, ensure_ascii=True), file=stream)
            print("build_matrix=" + json.dumps({"include": build_matrix}, ensure_ascii=True), file=stream)
    else:
        print(", ".join(job["target"] for job in result["build_jobs"]))


if __name__ == "__main__":
    main()
