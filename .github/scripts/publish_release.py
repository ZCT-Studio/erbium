# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026 ZCT Studio

"""只发布已有发行计划中指定的文件"""

import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
from urllib.parse import quote
from package_mod import package_target


MODRINTH = "https://api.modrinth.com/v2"
CURSEFORGE = "https://minecraft.curseforge.com/api"
CURSEFORGE_CORE = "https://api.curseforge.com/v1"
GITHUB_API = "https://api.github.com"
TYPES = {"release": "release", "rc": "beta", "beta": "beta", "alpha": "alpha", "snapshot": "alpha"}
FIELDS = {"mod": "MOD"}
MAIN_SLUG = "erbium-ukm"
REQUIRED_PROJECTS = {"mod": ()}
LOADERS = {
    "fabric": "Fabric",
    "quilt": "Quilt",
    "forge": "Forge",
    "neoforge": "NeoForge",
    "bukkit": "Bukkit",
    "spigot": "Spigot",
    "paper": "Paper",
    "purpur": "Purpur",
    "folia": "Folia",
}
MERGED_LOADERS = {"fabric", "quilt", "forge", "neoforge"}
PLUGIN_LOADERS = {"bukkit", "spigot", "paper", "purpur", "folia"}
MODRINTH_ENVIRONMENT = "client_or_server_prefers_both"


def storefront_loaders(job):
    loaders = job["platforms"]
    target_loader = job["loader"]
    build_loaders = list(dict.fromkeys(
        "bukkit" if loader in PLUGIN_LOADERS else loader
        for loader in loaders if loader != "quilt"
    ))
    _, target = package_target(job["games"], build_loaders)
    if not loaders or len(set(loaders)) != len(loaders) or any(loader not in LOADERS for loader in loaders):
        raise ValueError(f"Invalid storefront loader selection for {job['target']}: {loaders}")
    if target_loader == "universal":
        valid = (job["target"] == target and len(loaders) > 1
                 and set(loaders) <= MERGED_LOADERS)
    elif target_loader == "fml":
        valid = (job["target"] == target
                 and set(loaders) == {"forge", "neoforge"})
    elif target_loader == "bukkit":
        valid = (job["target"] == target
                 and set(loaders) <= PLUGIN_LOADERS)
    else:
        valid = (job["target"] == target and loaders[0] == target_loader
                 and (len(loaders) == 1 or set(loaders) == {"fabric", "quilt"}))
    if not valid:
        raise ValueError(f"Invalid storefront loader selection for {job['target']}: {loaders}")
    return loaders


def digest(path, algorithm):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, algorithm).hexdigest()


def env(name, pattern=None):
    value = os.environ.get(name, "")
    if not value or (pattern and not re.fullmatch(pattern, value)):
        raise ValueError(f"Configure {name} before publishing")
    return value


def invoke(args):
    result = subprocess.run(args, capture_output=True, text=True, encoding="utf-8")
    if result.returncode:
        raise RuntimeError(f"{args[0]} operation failed: {result.stderr.strip()}")
    return result.stdout


class HttpError(RuntimeError):
    def __init__(self, method, url, code, body):
        super().__init__(f"{method} {url} returned HTTP {code}: {body[:600]}")
        self.code = code
        self.body = body

    def rejects_curseforge_dependency(self, slug):
        if self.code != "400":
            return False
        try:
            payload = json.loads(self.body)
        except json.JSONDecodeError:
            return False
        return (isinstance(payload, dict) and payload.get("errorCode") == 1018
                and str(payload.get("errorMessage", "")).startswith(f"Invalid slug in project relations: '{slug}'"))


def request(url, method="GET", *, auth, fields=None, files=(), headers=(), binary=None, allow_missing=False):
    args = ["curl", "--silent", "--show-error", "--max-time", "180", "--request", method,
            "--user-agent", f'{os.environ.get("GITHUB_REPOSITORY", "ZCT-Studio/UniversalKeybindingLibrary")} release-ci',
            "--header", ": ".join(auth), "--write-out", "\n%{http_code}"]
    for key, value in headers:
        args.extend(("--header", f"{key}: {value}"))
    with tempfile.TemporaryDirectory() as temp:
        if fields:
            field, payload = fields
            data = Path(temp) / "metadata.json"
            data.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
            if field == "json":
                args.extend(("--header", "Content-Type: application/json", "--data-binary", f"@{data}"))
            else:
                args.extend(("--form", f"{field}=<{data};type=application/json"))
        for field, path, *name in files:
            filename = f";filename={name[0]}" if name else ""
            args.extend(("--form", f"{field}=@{path};type=application/java-archive{filename}"))
        if binary is not None:
            content_type, path = binary
            args.extend(("--header", f"Content-Type: {content_type}", "--data-binary", f"@{path}"))
        raw = invoke([*args, url])
    body, code = raw.rsplit("\n", 1)
    if code == "404" and allow_missing:
        return None
    if not code.startswith("2"):
        raise HttpError(method, url, code, body)
    return json.loads(body) if body.strip() else {}


def github_api_url():
    return os.environ.get("GITHUB_API_URL", GITHUB_API).rstrip("/")


def github_headers():
    return (
        ("Accept", "application/vnd.github+json"),
        ("X-GitHub-Api-Version", "2022-11-28"),
    )


def github_request(url, method="GET", *, auth, payload=None, binary=None, allow_missing=False):
    fields = ("json", payload) if payload is not None else None
    return request(url, method, auth=auth, fields=fields, headers=github_headers(),
                   binary=binary, allow_missing=allow_missing)


def resolve_tag_commit(api_base, repo, ref_obj, auth):
    obj = ref_obj["object"]
    while obj.get("type") == "tag":
        tag_data = github_request(f"{api_base}/repos/{repo}/git/tags/{obj['sha']}", auth=auth)
        obj = tag_data["object"]
    return obj["sha"]


def ensure_git_tag(repo, tag, commit_sha, auth, *, api_base=None, reuse_existing=False):
    """创建或幂等校验 Git Tag；指向不同提交时直接报错，禁止强制覆盖。"""
    api_base = (api_base or github_api_url()).rstrip("/")
    full_ref = f"refs/tags/{tag}"
    existing = github_request(f"{api_base}/repos/{repo}/git/ref/tags/{quote(tag, safe='/')}",
                              auth=auth, allow_missing=True)
    matched = None
    if isinstance(existing, dict) and existing.get("ref") == full_ref:
        matched = existing
    elif isinstance(existing, list):
        matched = next((item for item in existing if item.get("ref") == full_ref), None)
    if matched is not None:
        target_sha = resolve_tag_commit(api_base, repo, matched, auth)
        if target_sha.lower() == commit_sha.lower():
            print(f"Tag {tag} already points to {commit_sha}")
            return False
        if reuse_existing:
            print(f"Keeping existing tag {tag} at {target_sha}")
            return None
        raise ValueError(f"Tag {tag} already exists and points to {target_sha}, refusing to overwrite with {commit_sha}")
    github_request(f"{api_base}/repos/{repo}/git/refs", "POST", auth=auth,
                   payload={"ref": full_ref, "sha": commit_sha})
    print(f"Created tag {tag} -> {commit_sha}")
    return True


def format_time_tag(commit_sha, now=None):
    moment = now or datetime.now(timezone.utc)
    if moment.tzinfo is None:
        moment = moment.replace(tzinfo=timezone.utc)
    else:
        moment = moment.astimezone(timezone.utc)
    return f"Time/{moment.strftime('%Y%m%d-%H%M%S')}#{commit_sha[:7]}"


def publish_github_release(repo, entry, files, commit_sha, auth, *, api_base=None):
    """基于组件 Tag 创建或幂等更新 GitHub Release 并上传产物。"""
    api_base = (api_base or github_api_url()).rstrip("/")
    tag = entry["tag"]
    component = entry["component"]
    version = entry["version"]
    prerelease = bool(entry["prerelease"])
    make_latest = "false" if prerelease else "true"
    title = f"Erbium Plugin v{version}" if component == "plugin" else f"Erbium v{version}"
    body = entry["notes"]
    metadata = {
        "tag_name": tag,
        "target_commitish": commit_sha,
        "name": title,
        "body": body,
        "draft": False,
        "prerelease": prerelease,
        "make_latest": make_latest,
    }
    existing = github_request(f"{api_base}/repos/{repo}/releases/tags/{quote(tag, safe='')}",
                              auth=auth, allow_missing=True)
    if existing is None:
        release = github_request(f"{api_base}/repos/{repo}/releases", "POST", auth=auth, payload=metadata)
    else:
        patch_payload = {k: v for k, v in metadata.items() if k not in ("tag_name", "target_commitish")}
        release = github_request(f"{api_base}/repos/{repo}/releases/{existing['id']}", "PATCH",
                                 auth=auth, payload=patch_payload)

    existing_assets = {asset["name"]: asset for asset in release.get("assets", [])}
    upload_base = release["upload_url"].split("{", 1)[0]
    for file in files:
        prior = existing_assets.get(file.name)
        if prior is not None:
            expected_digest = "sha256:" + digest(file, "sha256")
            if prior.get("state") == "uploaded" and (
                prior.get("digest") == expected_digest
                or (not prior.get("digest") and prior.get("size") == file.stat().st_size)
            ):
                continue
            github_request(f"{api_base}/repos/{repo}/releases/assets/{prior['id']}", "DELETE", auth=auth)
        upload_url = f"{upload_base}?name={quote(file.name, safe='')}"
        github_request(upload_url, "POST", auth=auth, binary=("application/java-archive", file))
    return release


def publish_tags_and_github_releases(plan, all_entries, *, now=None):
    tags_plan = plan.get("tags")
    if not tags_plan:
        return []
    component_entries = tags_plan.get("components", [])
    create_time_tag = bool(tags_plan.get("time", False))
    if not component_entries and not create_time_tag:
        return []

    repo = env("GITHUB_REPOSITORY", r"[^/\s]+/[^/\s]+")
    commit_sha = env("GITHUB_SHA", r"[0-9a-fA-F]{40}")
    auth = ("Authorization", "Bearer " + env("GITHUB_TOKEN"))
    api_base = github_api_url()

    created_tags = []
    release_entries = []
    for entry in component_entries:
        result = ensure_git_tag(repo, entry["tag"], commit_sha, auth, api_base=api_base,
                                reuse_existing=plan.get("force_release", False))
        if result is not None:
            created_tags.append(entry["tag"])
            release_entries.append(entry)

    if create_time_tag:
        time_tag = format_time_tag(commit_sha, now=now)
        ensure_git_tag(repo, time_tag, commit_sha, auth, api_base=api_base)
        created_tags.append(time_tag)

    if plan.get("github_release", False) and release_entries:
        ordered = ordered_storefront(all_entries)
        release_order = ("api", "plugin", "mod")
        release_entries = sorted(
            release_entries,
            key=lambda item: release_order.index(item["component"])
            if item["component"] in release_order else len(release_order),
        )
        for entry in release_entries:
            component = entry["component"]
            files = []
            for _, asset_entry, asset_files in ordered:
                if asset_entry.get("release_component", asset_entry["component"]) == component:
                    files.extend(asset_files)
            if not files:
                raise ValueError(f"No built artifacts found for GitHub Release {entry['tag']}")
            print(f"Publishing GitHub Release {entry['tag']} ({len(files)} files)...")
            publish_github_release(repo, entry, files, commit_sha, auth, api_base=api_base)
            print(f"GitHub Release {entry['tag']}: done")
    return created_tags


def assets(plan, directory, skip_missing=False):
    seen = set()
    for job in plan["jobs"]:
        for entry in job["assets"]:
            files = []
            for name in entry["paths"]:
                file = directory / f'target-{job["target"]}' / name
                flat = directory / name
                # download-artifact extracts a single match directly into its destination.
                if file.is_file() and flat.is_file():
                    raise ValueError(f"Duplicate release asset in both artifact layouts: {name}")
                if not file.is_file() and flat.is_file():
                    file = flat
                if skip_missing and not file.exists():
                    continue
                if (file.name in seen or not file.is_file() or not file.name.endswith(f'+{job["target"]}.jar') or
                        re.search(r"-(sources|javadoc)(?:[.+-]|$)", file.name)):
                    raise ValueError(f"Missing, duplicated or non-product release asset: {file}")
                seen.add(file.name)
                files.append(file.resolve())
            yield job, entry, files


def release_notes(entries):
    versions = {}
    for job, entry, _ in entries:
        version = entry["version"]
        if version not in versions:
            versions[version] = ([], entry["notes"])
        versions[version][0].append(f'{entry["component"]} · {job["target"]}')
    return "\n\n".join(f'## [{version}]\n\n' + ", ".join(labels) + "\n\n" + notes
                       for version, (labels, notes) in versions.items()) + "\n"


def project_ids(prefix, auth):
    numeric = prefix == "CURSEFORGE"
    projects = {}
    slugs = {}
    for component, field in FIELDS.items():
        if numeric:
            reference = env(f"{prefix}_{field}_ID", r"\d+")
            project = request(f"{CURSEFORGE_CORE}/mods/{reference}", auth=auth)["data"]
        else:
            reference = env(f"{prefix}_{field}_ID", r"[A-Za-z0-9_-]+")
            project = request(f"{MODRINTH}/project/{reference}", auth=auth)
        projects[component], slugs[component] = str(project["id"]), project["slug"]
    if slugs["mod"] != MAIN_SLUG:
        raise ValueError(f"{prefix} main project must use the slug {MAIN_SLUG}")
    return projects, slugs


def modrinth(job, entry, files, ids, *, force_run=None):
    component = entry["component"]
    project = ids[component]
    auth = ("Authorization", env("MODRINTH_TOKEN"))
    loaders = storefront_loaders(job)
    dependencies = [{"project_id": ids[required], "dependency_type": "required"}
                    for required in REQUIRED_PROJECTS[component]]
    version = entry["version"] + ("." if "+" in entry["version"] else "+") + job["target"]
    old = request(f"{MODRINTH}/project/{project}/version/{quote(version, safe='')}", auth=auth, allow_missing=True)
    if old is not None and force_run:
        hashes = {f["filename"]: f["hashes"]["sha512"] for f in old["files"]}
        if hashes != {file.name: digest(file, "sha512") for file in files}:
            version += f".build.{force_run}"
            old = request(f"{MODRINTH}/project/{project}/version/{quote(version, safe='')}",
                          auth=auth, allow_missing=True)
    environment = "server_only" if job["loader"] == "bukkit" else MODRINTH_ENVIRONMENT
    if old is not None:
        expected = {f.name: digest(f, "sha512") for f in files}
        existing = {f["filename"]: f["hashes"]["sha512"] for f in old["files"]}
        if existing != expected:
            raise ValueError(f"Modrinth already has different files for {component} {version}")
        fields = {}
        for key, desired in (("loaders", loaders), ("game_versions", job["games"])):
            if set(old[key]) != set(desired):
                fields[key] = desired
        old_deps = old.get("dependencies", [])
        unmanaged = [dep for dep in old_deps if dep.get("project_id") not in ids.values()]
        managed = {(dep.get("project_id"), dep["dependency_type"], dep.get("version_id"))
                   for dep in old_deps if dep.get("project_id") in ids.values()}
        desired = {(dep["project_id"], dep["dependency_type"], None) for dep in dependencies}
        if managed != desired:
            fields["dependencies"] = unmanaged + dependencies
        if fields:
            request(f"{MODRINTH}/version/{old['id']}", "PATCH", auth=auth, fields=("json", fields))
        if old.get("environment") != environment:
            # v2 的版本编辑接口不更新运行环境
            route = MODRINTH.removesuffix("/v2") + f"/v3/version/{old['id']}"
            request(route, "PATCH", auth=auth, fields=("json", {"minecraft_mod": {"environment": environment}}))
        return
    parts = [(f"jar{i}", file) for i, file in enumerate(files)]
    metadata = {"project_id": project, "name": f'{entry["version"]} · {job["target"]}', "version_number": version,
                "changelog": entry.get("storefront_notes", entry["notes"]), "game_versions": job["games"], "loaders": loaders,
                "version_type": TYPES[entry["channel"]],
                "environment": environment,
                "featured": False, "file_parts": [part for part, _ in parts], "primary_file": parts[0][0],
                "dependencies": dependencies}
    request(f"{MODRINTH}/version", "POST", auth=auth, fields=("data", metadata), files=parts)


def curseforge_versions(job):
    # 由上传 API 在项目上下文中解析标签名称；CurseForge 插件项目与模组项目分开，插件项目仅传 MC 版本列表
    if job["loader"] == "bukkit":
        return list(job["games"])
    return [*job["games"], *(LOADERS[loader] for loader in storefront_loaders(job)), "Client", "Server"]


def curseforge(job, entry, files, ids, version_names, slugs, *, force_run=None):
    component = entry["component"]
    project_key = "plugin" if job["loader"] == "bukkit" else component
    project = ids[project_key]
    auth = ("X-Api-Token", env("CURSEFORGE_TOKEN"))
    core = ("x-api-key", env("CURSEFORGE_API_KEY"))
    existing = {}
    index = 0
    while True:
        page = request(f"{CURSEFORGE_CORE}/mods/{project}/files?index={index}&pageSize=50", auth=core)
        existing.update((file["fileName"], file) for file in page["data"])
        index += len(page["data"])
        if not page["data"] or index >= page["pagination"]["totalCount"]:
            break
    required = () if project_key == "plugin" else REQUIRED_PROJECTS[component]
    relations = [{"projectID": int(ids[key]), "slug": slugs[key], "type": "requiredDependency"} for key in required]
    for file in reversed(files):
        name = file.name
        old = existing.get(name)
        if old:
            expected = digest(file, "sha1")
            if not curseforge_has_hash(old, expected) and force_run:
                name = f"{file.stem}.build.{force_run}{file.suffix}"
                old = existing.get(name)
            if old and not curseforge_has_hash(old, expected):
                raise ValueError(f"CurseForge already has a different file named {name}")
        if old:
            desired = {(int(ids[key]), 3) for key in required}
            old_deps = old.get("dependencies", [])
            our_ids = {int(value) for value in ids.values()}
            managed = {(dep["modId"], dep["relationType"]) for dep in old_deps if dep["modId"] in our_ids}
            update = {}
            old_types = {name.casefold() for name in old["gameVersions"]}
            old_loaders = old_types & MERGED_LOADERS
            loader_mismatch = project_key != "plugin" and old_loaders != set(job["platforms"])
            if loader_mismatch or not {name.casefold() for name in version_names} <= old_types:
                update["gameVersionNames"] = version_names
            if managed != desired:
                extras = [dep for dep in old_deps if dep["modId"] not in our_ids]
                relation_types = {1: "embeddedLibrary", 2: "optionalDependency", 3: "requiredDependency",
                                  4: "tool", 5: "incompatible", 6: "include"}
                preserved = []
                for dep in extras:
                    kind = relation_types.get(dep["relationType"])
                    if kind is None or kind == "include":
                        raise ValueError(f"Cannot preserve CurseForge dependency type {dep['relationType']}")
                    dep_id = dep["modId"]
                    slug = request(f"{CURSEFORGE_CORE}/mods/{dep_id}", auth=core)["data"]["slug"]
                    preserved.append({"projectID": int(dep_id), "slug": slug, "type": kind})
                update["relations"] = {"projects": preserved + relations}
            if update:
                update["fileID"] = old["id"]
                request(f"{CURSEFORGE}/projects/{project}/update-file", "POST", auth=auth,
                        fields=("metadata", update))
            continue
        metadata = {"displayName": Path(name).stem, "changelog": entry.get("curseforge_notes", entry.get("storefront_notes", entry["notes"])), "changelogType": "markdown",
                    "gameVersionNames": version_names, "releaseType": TYPES[entry["channel"]]}
        if relations:
            metadata["relations"] = {"projects": relations}
        request(f"{CURSEFORGE}/projects/{project}/upload-file", "POST", auth=auth,
                fields=("metadata", metadata), files=[("file", file, name)])


def curseforge_has_hash(old, expected):
    return any(item["algo"] == 1 and item["value"].lower() == expected for item in old["hashes"])


def ordered_storefront(entries):
    loader_order = ("universal", "fml", "forge", "fabric", "quilt", "neoforge", "bukkit")
    component_order = ("mod", "api")

    def release_key(entry):
        job, asset, _ = entry
        game_version = tuple(map(int, job["game"].split(".")))
        return (game_version, -loader_order.index(job["loader"]), -component_order.index(asset["component"]))

    return sorted(entries, key=release_key, reverse=True)


def publish_modrinth(storefront, ids, *, force_run=None):
    """发布至 Modrinth，操作具有幂等性，可安全重试"""
    for job, entry, files in ordered_storefront(storefront):
        modrinth(job, entry, files, ids, force_run=force_run)


def publish_curseforge(storefront, ids, versions, slugs, *, force_run=None):
    """发布至 CurseForge，暂缓平台拒绝关联必需主项目的组件"""
    deferred = set()
    main_slug = slugs["mod"]
    for job, entry, files in ordered_storefront(storefront):
        component = entry["component"]
        if component in deferred:
            continue
        try:
            curseforge(job, entry, files, ids, versions[job["target"]], slugs, force_run=force_run)
        except HttpError as error:
            if "mod" not in REQUIRED_PROJECTS[component] or not error.rejects_curseforge_dependency(main_slug):
                raise
            deferred.add(component)
            print(f"::warning title=CurseForge dependency unavailable::Deferred {component} starting at {job['target']}. "
                  f"CurseForge rejected the required {main_slug} project relation (1018). "
                  "Retry publishing when the main project can be linked.")
    return deferred


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--plan", type=Path)
    parser.add_argument("--artifacts", type=Path)
    parser.add_argument("--sync", choices=("modrinth", "curseforge"))
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    if args.sync:
        if args.sync == "modrinth":
            request(f"{MODRINTH}/project/{env('MODRINTH_MOD_ID', r'[A-Za-z0-9_-]+')}", "PATCH", auth=("Authorization", env("MODRINTH_TOKEN")),
                    fields=("json", {"body": Path("Modrinth.md").read_text(encoding="utf-8")}))
        else:
            projects = [env("CURSEFORGE_MOD_ID", r"\d+")]
            if os.environ.get("CURSEFORGE_PLUGIN_ID", "").strip():
                projects.append(env("CURSEFORGE_PLUGIN_ID", r"\d+"))
            auth = ("X-Api-Token", env("CURSEFORGE_TOKEN"))
            metadata = {"description": Path("CurseForge.md").read_text(encoding="utf-8"),
                        "descriptionType": "markdown"}
            for project in dict.fromkeys(projects):
                request(f"{CURSEFORGE}/projects/{project}/update-project", "POST",
                        auth=auth, fields=("metadata", metadata))
        return
    if args.plan is None or args.artifacts is None:
        parser.error("Provide --plan and --artifacts")
    plan = json.loads(args.plan.read_text(encoding="utf-8"))
    if not plan.get("should_release", False):
        raise ValueError("Release not triggered: version unchanged or [no-release] flag present")
    all_entries = list(assets(plan, args.artifacts, skip_missing=args.dry_run))
    if not all_entries:
        raise ValueError("No release assets")
    # SNAPSHOT 版本不发布到第三方平台（Modrinth / CurseForge）
    storefront = [entry for entry in all_entries if entry[1]["channel"] != "snapshot"]

    if args.dry_run:
        ordered = ordered_storefront(all_entries)
        print(release_notes(ordered))
        for _, _, files in ordered:
            print(*(file.name for file in files), sep="\n")
        return

    destinations = plan.get("storefronts", ["modrinth", "curseforge"])
    if set(destinations) - {"modrinth", "curseforge"}:
        raise ValueError(f"Invalid storefronts in release plan: {destinations}")
    has_github_or_tags = bool(plan.get("tags"))
    if not destinations and not has_github_or_tags:
        raise ValueError(f"Invalid storefronts in release plan: {destinations}")

    # 1. 创建组件版本 Tag / 全局构建 Time Tag，并在未设置 [no-github] 时发布 GitHub Release
    if has_github_or_tags:
        publish_tags_and_github_releases(plan, all_entries)

    # 2. 发布非 SNAPSHOT 产物至第三方平台（Modrinth / CurseForge）
    if not destinations:
        print("Skipping Modrinth/CurseForge: no storefront destinations selected")
        return
    if not storefront:
        print("Skipping Modrinth/CurseForge: SNAPSHOT releases are not published to third-party storefronts")
        return

    # 上传前核对所选平台的项目身份和凭据
    if "modrinth" in destinations:
        mr, _ = project_ids("MODRINTH", ("Authorization", env("MODRINTH_TOKEN")))
    cf_mod = [entry for entry in storefront if entry[0]["loader"] != "bukkit"]
    cf_plugin = [entry for entry in storefront if entry[0]["loader"] == "bukkit"]
    cf_plugin_id = os.environ.get("CURSEFORGE_PLUGIN_ID", "").strip()
    cf_storefront = list(cf_mod)
    if cf_plugin:
        if cf_plugin_id:
            if not re.fullmatch(r"\d+", cf_plugin_id):
                raise ValueError("Configure numeric CURSEFORGE_PLUGIN_ID before publishing plugins to CurseForge")
            cf_storefront.extend(cf_plugin)
        else:
            print("Skipping CurseForge plugin upload: CURSEFORGE_PLUGIN_ID is not configured")
    if "curseforge" in destinations and cf_storefront:
        cf, slugs = project_ids("CURSEFORGE", ("x-api-key", env("CURSEFORGE_API_KEY")))
        if cf_plugin and cf_plugin_id:
            plugin_project = request(f"{CURSEFORGE_CORE}/mods/{cf_plugin_id}",
                                     auth=("x-api-key", env("CURSEFORGE_API_KEY")))["data"]
            cf["plugin"], slugs["plugin"] = str(plugin_project["id"]), plugin_project["slug"]
        env("CURSEFORGE_TOKEN")
        versions = {job["target"]: curseforge_versions(job) for job, _, _ in cf_storefront}

    run_id = env("GITHUB_RUN_ID", r"\d+") if plan.get("force_release") else None
    if "modrinth" in destinations:
        print("Publishing to Modrinth...")
        publish_modrinth(storefront, mr, force_run=run_id)
        print("Modrinth: done")
    if "curseforge" in destinations:
        if not cf_storefront:
            print("Skipping CurseForge: no eligible artifacts configured")
        else:
            print("Publishing to CurseForge...")
            deferred = publish_curseforge(cf_storefront, cf, versions, slugs, force_run=run_id)
            if deferred:
                print("CurseForge: deferred " + ", ".join(sorted(deferred)))
            else:
                print("CurseForge: done")


if __name__ == "__main__":
    main()
