<p align="center">
  <img src="public/proprietary/erbium_banner.svg" alt="Erbium" />
</p>

<p align="center">
  <a href="https://github.com/ZCT-Studio/erbium/releases"><img src="https://img.shields.io/github/v/release/ZCT-Studio/erbium?style=flat-square&amp;logo=github&amp;filter=MOD%2F%2A&amp;sort=date&amp;color=007ec6" alt="Release" /></a>
  <a href="https://github.com/ZCT-Studio/erbium/releases"><img src="https://img.shields.io/github/downloads/ZCT-Studio/erbium/total?style=flat-square&amp;logo=github&amp;label=GitHub%20Downloads&amp;color=4c1" alt="GitHub Downloads" /></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/erbium-ukm"><img src="https://img.shields.io/curseforge/dt/1860729?style=flat-square&amp;logo=curseforge&amp;logoColor=white&amp;label=CurseForge&amp;color=f16436" alt="CurseForge Downloads" /></a>
  <a href="https://github.com/ZCT-Studio/erbium/stargazers"><img src="https://img.shields.io/github/stars/ZCT-Studio/erbium?style=flat-square&amp;logo=github&amp;color=dfb317" alt="Stars" /></a>
  <a href="https://github.com/ZCT-Studio/erbium/blob/main/LICENSE.md"><img src="https://img.shields.io/badge/license-MPL--2.0%20%2B%20All%20Rights%20Reserved%20%28assets%29-007ec6?style=flat-square" alt="License: MPL-2.0 + All Rights Reserved (assets)" /></a>
</p>

<p align="center">
  <a href="https://er-gl.zct-studio.cn/">Website</a> ·
  <a href="https://wiki.er-gl.zct-studio.cn/">Wiki</a> ·
  <a href="https://er-gl.zct-studio.cn/download/">Download</a>
</p>

Erbium is a keyboard and mouse binding manager and keybinding API for Minecraft Java Edition. It supports local bindings and optional shortcuts offered by servers.

## Sites & repositories

| Project | Website / Downloads | Repository | License |
| --- | --- | --- | --- |
| **Erbium** (this repo) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/erbium-ukm) | [ZCT-Studio/erbium](https://github.com/ZCT-Studio/erbium) | MPL-2.0 |
| **Erbium-Web** | [er-gl.zct-studio.cn](https://er-gl.zct-studio.cn) | [ZCT-Studio/erbium-web](https://github.com/ZCT-Studio/erbium-web) | Source-Available · All Rights Reserved |
| **Erbium-Wiki** | [wiki.er.zct-studio.cn](https://wiki.er.zct-studio.cn) | [ZCT-Studio/erbium-wiki](https://github.com/ZCT-Studio/erbium-wiki) | CC-BY-SA 4.0 |
| **Erbium-Studio** | [studio.er.zct-studio.cn](https://studio.er.zct-studio.cn) | [ZCT-Studio/erbium-studio](https://github.com/ZCT-Studio/erbium-studio) | GNU AGPL-3.0 |

## Supported versions

Release targets cover Minecraft 1.20, 1.20.1, 1.21, 1.21.1, 1.21.9–1.21.11, and 26.1–26.4 (including 26.1.1 and 26.1.2). Fabric/Quilt and Forge are targeted across these versions; NeoForge targets start at 1.21. The Bukkit-compatible plugin targets the same game versions. Choose a release file by its version and platform labels; the exact release files may cover multiple versions or loaders.

## Quick start

1. Install the mod JAR for your Minecraft version and loader in `mods`.
2. Open **Options → Controls → Key Binds** (you can optionally bind a global shortcut for **Open Erbium** inside the screen).
3. Search for an action by name or category, select its binding, and enter a key or a combination of up to four inputs.
4. Choose **Single**, **Double**, **Hold**, **Release**, or **Change** where available. Change triggers on both press and release. Use the conflict indicators to find overlapping bindings; settings also let you adjust the hold threshold, chord and double-press intervals, and whether to prefer longer combinations. Preferring longer combinations can delay shorter bindings.

Custom bindings can send chat messages, run commands, or redirect to another key. For example, bind **R** to send **Space**, or bind a shortcut to a command you use regularly.

## Visual keyboard and personalization

The visual keyboard follows the main Conflicts and Unbound filters. Enable Single to hide combinations and inspect individual key availability. Tooltips can display current bindings alongside action names.

Settings also include strict combination order, optional themes and decorations, and achievements. Strict order is disabled by default; when enabled, combinations must be pressed in their configured order. Achievement and theme unlock records are stored at user level under the platform data directory (`%APPDATA%\io.github.zct_studio.erbium\data\`, `$XDG_DATA_HOME/io.github.zct_studio.erbium/data/` or `~/.local/share/io.github.zct_studio.erbium/data/`, and `~/Library/Application Support/io.github.zct_studio.erbium/data/`), shared across instances.

## Modpack defaults

Open Erbium and select **Settings → Profiles → Default** to use and edit the Default profile. If you change it, Erbium offers **Sync to your profile** or **Save only** when you switch profiles or close the keybinding screen.

Distribute `config/erbium/profiles/_default/` with the modpack. It contains `_ProfileMain.properties` for Erbium settings and separate files for third-party binding categories. New instances use the bundled defaults. Existing players can restore the defaults from Erbium settings.

The player profile lives in `config/erbium/profiles/_user/`. **Do not save third-party profiles** lets the third-party mods manage their own settings and keeps existing Erbium category files on disk.

## Switching and sharing profiles

Open **Settings → Profiles**. Select a card to apply it immediately. Use the card menu to copy or export the profile, or to change a custom profile's name, description, and icon. Your player profile always stays first and displays your Minecraft account name in brackets. Custom profiles can use the same name. The **Default** card beside it activates the modpack defaults. Its menu can copy the defaults to your player profile or restore Erbium’s built-in values. Use **Reset to Default profile** on any other card to replace its settings and keybindings with the modpack defaults.

The bottom-right buttons create a profile from the modpack defaults, open `erbium/input/`, and refresh the list, in that order. You can also drag a ZIP directly onto the Profiles page. To import from a folder, drop a ZIP into `erbium/input/` or `config/erbium/profiles/`. Erbium scans for imports at startup and when the Profiles page refreshes. It skips duplicate names. After a successful import, Erbium removes the ZIP from either folder.

Exports are saved to `erbium/output/` and contain one folder named after the profile, its description, and its icon. Extract that folder directly under `config/erbium/profiles/` to use it. Player profile exports use your Minecraft account name, the default keyboard icon, and an empty description. Names starting with an underscore are reserved.

Icons can be JSON or JSON5. Set `type` to `default`, `empty`, `text`, or `pixel`. A pixel icon uses `normal.pixels`, with `.` for transparency, `X` for the theme color, and optional `palette` entries for other symbols. A text icon accepts a string or individual characters with optional colors. The hovered-only design is used for both hover and press. For an icon with only an extra pressed design, hover shows that design and pressing returns to normal.

## Server setup

| Environment | Install |
| --- | --- |
| Local bindings | Client mod in `mods`. |
| Dedicated modded server | Matching Erbium mod in the server's `mods` folder and on participating clients. |
| Bukkit, Spigot, Paper, Purpur, or Folia | Erbium plugin in the server's `plugins` folder and the Erbium mod on participating clients. |

Use the game version and loader tags on each release file. Players can review server bindings, rebind them locally, or disable them.

For example, save the following as `config/erbium/server.json` in the server directory:

```json
{
  "commands": [
    {
      "id": "hello",
      "name": "Say hello",
      "key": "F9",
      "msg": "/me waves",
      "context": "IN_GAME"
    }
  ],
  "redirects": [
    {
      "id": "jump",
      "name": "Space shortcut",
      "key": "R",
      "target": "key.keyboard.space",
      "context": "IN_GAME"
    }
  ]
}
```

Erbium creates this file with empty mappings if it does not exist. IDs must be unique across both lists. Optional `category` and `trigger` fields customize the category and gesture; `trigger` defaults to `SINGLE` and can also be `DOUBLE`, `HOLD`, `RELEASE`, or `CHANGE`. `context` can be a named context or an array of context identifiers. `refreshCooldownSeconds` controls the server translation refresh cooldown and defaults to 900 seconds.

The command runs as the player with that player's server permissions. The redirect sends key input, so its effect depends on the client's active bindings. Older clients fall back to Single for trigger types they do not support.

## Development

Pull requests that change the unreleased changelog must use fragments named after the PR number, such as `changelogs/unreleased/pr42.fixed.md` or `changelogs/unreleased/pr42.added.md`. Mod, Bukkit plugin, and public API entries share the same fragment directory. Mark plugin-only entries with `[#Bukkit]` and shared entries with `[#API]`. Use the same workflow for direct commits when a PR number is available. Direct commits without a PR number may edit Unreleased directly.

Run `python changelogs/unreleased/0.merge_changelogs` to merge pending fragments and generate links for references such as `[Issue#1]` and `[PR#2]`. See the [changelog guide](CHANGELOG.README.md).

Client mods can register shortcuts, choose default gestures, and query key state through the public API. Server mods and Bukkit plugins can register shortcuts and receive press and release events with the player's UUID.

- [Gradle targets, builds, and CI](gradle/README.md)
- [Changelog](CHANGELOG.md)
- [License](LICENSE.md)

When reporting a problem, include the Minecraft version, loader or server platform, Erbium JAR filename, and steps to reproduce it. For server bindings, include both the client and server environments.
