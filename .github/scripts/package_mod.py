# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026-2027 ZCT Studio

"""Combine loader JARs and collapse games only when their runtime entries agree."""

import argparse
import io
import json
from pathlib import Path
import re
import tomllib
from tempfile import NamedTemporaryFile
import zipfile

SERIES = dict(line.split("=") for line in
              (Path(__file__).resolve().parents[2] / "gradle/mod-series.properties").read_text().splitlines()
              if line.strip())
BASE_GAME = {game: base for base, versions in SERIES.items() for game in versions.split(",")}

DESCRIPTORS = {
    "fabric": "fabric.mod.json",
    "forge": "META-INF/mods.toml",
    "neoforge": "META-INF/neoforge.mods.toml",
    "bukkit": "plugin.yml",
}
ARTIFACT_PREFIX = "erbium"
MANIFEST = "META-INF/MANIFEST.MF"
COMMON = {"erbium.mixins.json", "io/github/zct_studio/erbium/api/Erbium.class",
          "META-INF/services/io.github.zct_studio.erbium.api.Erbium"}
BUKKIT_COMMON = {"io/github/zct_studio/erbium/bukkit/ErbiumPlugin.class",
                 "io/github/zct_studio/erbium/api/server/Erbium.class",
                 "META-INF/services/io.github.zct_studio.erbium.api.server.Erbium"}


def entries(path):
    with zipfile.ZipFile(path) as archive:
        result = {}
        for item in archive.infolist():
            if item.is_dir():
                continue
            if item.filename in result:
                raise ValueError(f"Duplicate archive entry in {path}: {item.filename}")
            result[item.filename] = archive.read(item)
        return result


def version_key(version):
    if not re.fullmatch(r"\d+(?:\.\d+)+", version):
        raise ValueError(f"Invalid Minecraft version: {version}")
    return tuple(map(int, version.split(".")))


def input_jar(directory, loader, game):
    pattern = re.compile(rf"{ARTIFACT_PREFIX}-v([0-9A-Za-z.+-]+)\+{loader}{re.escape(game)}\.jar")
    inputs = [(path, match[1]) for path in directory.glob(f"{ARTIFACT_PREFIX}-*.jar")
              if (match := pattern.fullmatch(path.name))]
    if len(inputs) != 1:
        raise ValueError(f"Expected exactly one {loader}@{game} JAR in {directory}, found {len(inputs)}")
    return inputs[0]


def dependency_range(document, key):
    deps = document["dependencies"]["erbium"]
    return next(dep["versionRange"] for dep in deps if dep["modId"] == key)


def merge_descriptors(loader, parts, games, version, open_ended, coverage):
    if loader == "bukkit":
        documents = [data.decode() for data in parts]
        for game, source in zip(games, documents, strict=True):
            if (f"version: '{version}'" not in source and f'version: "{version}"' not in source
                    and f"version: {version}" not in source):
                raise ValueError(f"Incorrect Bukkit descriptor version for {game}")
            if "folia-supported: true" not in source or "api-version:" not in source:
                raise ValueError(f"Incomplete Bukkit plugin.yml for {game}")
        if any(documents[0] != document for document in documents):
            raise ValueError("Bukkit plugin.yml differs across selected games")
        return parts[0]

    if loader == "fabric":
        documents = [json.loads(data) for data in parts]
        for game, document in zip(games, documents, strict=True):
            series = SERIES.get(game, game).split(",")
            if document["id"] != "erbium" or document["version"] != version or document["depends"]["minecraft"] not in ([game], game, series, f">={game}"):
                raise ValueError(f"Incorrect Fabric descriptor for {game}")
        floors = [document["depends"].pop("fabricloader") for document in documents]
        for document in documents:
            document["depends"]["minecraft"] = f">={games[0]}" if open_ended else coverage
        if any(documents[0] != document for document in documents):
            raise ValueError("Fabric metadata differs outside supported games and loader floors")
        documents[0]["depends"]["fabricloader"] = max(floors, key=lambda value: version_key(value.removeprefix(">=")))
        return (json.dumps(documents[0], indent=2, ensure_ascii=False) + "\n").encode()

    templates = []
    floors = []
    for game, data in zip(games, parts, strict=True):
        source = data.decode()
        document = tomllib.loads(source)
        if document["mods"][0]["modId"] != "erbium" or document["mods"][0]["version"] != version:
            raise ValueError(f"Incorrect {loader} descriptor for {game}")
        game_range = dependency_range(document, "minecraft")
        series = ",".join(f"[{v}]" for v in SERIES.get(game, game).split(","))
        if game_range not in (f"[{game}]", series, f"[{game},)"):
            raise ValueError(f"Incorrect Minecraft range for {loader}@{game}")
        floor_range = dependency_range(document, loader)
        floor = floor_range.removeprefix("[").removesuffix(",)")
        # Forge and NeoForge supply game-specific loader versions. The common
        # lower bound remains compatible with the earliest supported game.
        floors.append(floor)
        segments = source.split("[[dependencies.erbium]]")
        rewritten = [segments[0]]
        for segment in segments[1:]:
            if 'modId="minecraft"' in segment:
                segment = segment.replace(f'versionRange="{game_range}"', 'versionRange="@games@"')
            elif f'modId="{loader}"' in segment:
                segment = segment.replace(f'versionRange="{floor_range}"', 'versionRange="@loader@"')
            rewritten.append(segment)
        templates.append("[[dependencies.erbium]]".join(rewritten))
    if any(templates[0] != template for template in templates):
        raise ValueError(f"{loader} metadata differs outside supported games and loader floors")
    floor = min(floors, key=lambda value: version_key(value.split("-", 1)[0]))
    game_range = f"[{games[0]},)" if open_ended else ",".join(f"[{game}]" for game in coverage)
    return templates[0].replace("@games@", game_range).replace("@loader@", f"[{floor},)").encode()


def package_target(games, loaders):
    games = sorted(set(games), key=version_key)
    loaders = sorted(set(loaders))
    label = loaders[0] if len(loaders) == 1 else "fml" if loaders == ["forge", "neoforge"] else "universal"
    return label, label + ("Merged" if len(loaders) == 1 and len(games) > 1 else "") + games[0]


def package(directory, destination, games, loaders, latest=None):
    if not games or not loaders or len(set(games)) != len(games) or len(set(loaders)) != len(loaders):
        raise ValueError("Select unique games and loaders")
    games = sorted(games, key=version_key)
    loaders = sorted(loaders)
    if set(loaders) - DESCRIPTORS.keys():
        raise ValueError(f"Unsupported loader selection: {loaders}")
    if "bukkit" in loaders and len(loaders) > 1:
        raise ValueError(f"Cannot combine Bukkit plugin with mod loaders: {loaders}")
    inputs = games if "bukkit" in loaders else sorted({BASE_GAME.get(g, g) for g in games}, key=version_key)
    merged = {}
    product_version = None
    for loader in loaders:
        shared = None
        metadata = []
        required_common = BUKKIT_COMMON if loader == "bukkit" else COMMON
        for game in inputs:
            path, version = input_jar(directory, loader, game)
            if product_version is not None and product_version != version:
                raise ValueError("Selected targets have different Erbium versions")
            product_version = version
            content = entries(path)
            descriptors = content.keys() & set(DESCRIPTORS.values())
            if descriptors != {DESCRIPTORS[loader]} or not required_common <= content.keys():
                raise ValueError(f"Incorrect loader descriptor or missing runtime entries in {path}")
            metadata.append(content.pop(DESCRIPTORS[loader]))
            if MANIFEST not in content:
                raise ValueError(f"Missing JAR manifest in {path}")
            content.pop(MANIFEST)
            if shared is not None and shared != content:
                files = sorted(name for name in shared.keys() | content.keys() if shared.get(name) != content.get(name))
                raise ValueError(f"Cannot share {loader} runtime across {games}: {', '.join(files)}")
            shared = content
        for name, data in shared.items():
            if name in merged and merged[name] != data:
                raise ValueError(f"Loader implementations collide: {name}")
            merged[name] = data
        merged[DESCRIPTORS[loader]] = merge_descriptors(loader, metadata, inputs, product_version, inputs[-1] == latest, games)

    manifest = "Manifest-Version: 1.0\r\nAutomatic-Module-Name: io.github.zct_studio.erbium\r\n"
    if "forge" in loaders:
        manifest += "MixinConfigs: erbium.mixins.json\r\n"
    merged[MANIFEST] = (manifest + "\r\n").encode()
    _, target = package_target(games, loaders)
    output = destination / f"{ARTIFACT_PREFIX}-v{product_version}+{target}.jar"
    destination.mkdir(parents=True, exist_ok=True)
    # Write fully before replacing any earlier package of the same target.
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for name, data in sorted(merged.items(), key=lambda pair: (pair[0] != MANIFEST, pair[0])):
            info = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            archive.writestr(info, data)
    with NamedTemporaryFile(dir=destination, suffix=".tmp", delete=False) as temporary:
        temporary.write(buffer.getbuffer())
        staging = Path(temporary.name)
    try:
        staging.replace(output)
    finally:
        staging.unlink(missing_ok=True)
    return output


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--inputs", type=Path, default=Path("build_product/mod"))
    parser.add_argument("--output", type=Path, default=Path("build_product/mod"))
    parser.add_argument("--games", required=True)
    parser.add_argument("--loaders", default="fabric,forge,neoforge")
    parser.add_argument("--latest", help="Newest configured Minecraft target")
    args = parser.parse_args()
    print(package(args.inputs, args.output, args.games.split(","), args.loaders.split(","), args.latest))


if __name__ == "__main__":
    main()
