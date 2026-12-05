# Erbium

Erbium is a keyboard and mouse binding manager and keybinding API for Minecraft Java Edition. It supports local bindings and optional shortcuts offered by servers.

## Quick start

1. Install the mod JAR for your Minecraft version and loader in `mods`.
2. Press **Left Ctrl + K** or open **Options → Controls → Key Binds**.
3. Search for an action by name or category, select its binding, and enter a key or a combination of up to four inputs.
4. Choose **Single**, **Double**, or **Hold**. Use the conflict indicators to find overlapping bindings and adjust the hold threshold in settings if needed.

Custom bindings can send chat messages, run commands, or redirect to another key combination. For example, bind **R** to send **Space**, or bind a shortcut to a command you use regularly.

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
- [Server binding acceptance setup](tests/server-bindings/README.md)
- [Mod changelog](CHANGELOG.md) · [API changelog](CHANGELOG.API.md)
- [License](LICENSE)

When reporting a problem, include the Minecraft version, loader or server platform, Erbium JAR filename, and steps to reproduce it. For server bindings, include both the client and server environments.
