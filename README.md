# Erbium

Erbium is a keyboard and mouse binding manager and keybinding API for Minecraft Java Edition. It supports local bindings and optional shortcuts offered by servers.

## Quick start

1. Install the mod JAR for your Minecraft version and loader in `mods`.
2. Press **Left Ctrl + K** or open **Options → Controls → Key Binds**.
3. Search for an action by name or category, select its binding, and enter a key or a combination of up to four inputs.
4. Choose **Single**, **Double**, or **Hold**. Use the conflict indicators to find overlapping bindings and adjust the hold threshold in settings if needed.

Custom bindings can send chat messages, run commands, or redirect to another key combination. For example, bind **R** to send **Space**, or bind a shortcut to a command you use regularly.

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

The command runs as the player with that player's server permissions. The redirect sends a key input, so its effect depends on the client's active bindings.

## Development

Client mods can register shortcuts, choose default gestures, and query key state through the public API. Server mods and Bukkit plugins can register shortcuts and receive press and release events with the player's UUID.

- [Gradle targets, builds, and CI](gradle/README.md)
- [Mod changelog](CHANGELOG.md) · [API changelog](CHANGELOG.API.md)
- [License](LICENSE)

When reporting a problem, include the Minecraft version, loader or server platform, Erbium JAR filename, and steps to reproduce it. For server bindings, include both the client and server environments.
