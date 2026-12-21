# Erbium

Erbium is a keyboard and mouse binding manager and keybinding API for Minecraft Java Edition. Local key management works with the client mod alone; servers can optionally offer additional shortcuts.

## Features

- Search and edit bindings by action or category, with combinations of up to four inputs.
- Choose Single, Double, Hold, Release, or Change (press and release) where supported.
- Adjust chord timing, hold and double-press thresholds, strict combination order, and preference for longer combinations.
- Inspect context-aware conflicts and available keys with the visual keyboard, including conflict, unbound, and single-key filters.
- Create shortcuts for chat messages, commands, or redirects to other keys.
- Create, switch, import, and export profiles, including defaults for modpacks.
- Personalize the interface with themes and decorations, and unlock achievements and collectible themes.

## Getting started

Install the mod JAR matching your Minecraft version and loader in `mods`. Open **Options → Controls → Key Binds**. You can optionally assign a shortcut to **Open Erbium**; it is unbound by default in 1.4.0.

## Server setup

Local bindings do not require a server installation. To offer server-defined bindings, install the corresponding Erbium mod on a dedicated modded server or the Erbium plugin in `plugins` on Bukkit, Spigot, Paper, Purpur, or Folia. Participating players need the client mod.

Server owners can define command and redirect mappings in `config/erbium/server.json`. Commands run with the player's existing permissions. Players can review, rebind, or disable server bindings locally. Server mods and Bukkit plugins can also register shortcuts through the server API and receive press and release events with the player's UUID.

Choose release files by their Minecraft version and platform tags.

For detailed setup, profile sharing, and development information, see the [GitHub README](https://github.com/ZCT-Studio/erbium).
