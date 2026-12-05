# Erbium

Erbium gives Minecraft Java Edition players one place to manage keyboard and mouse shortcuts. Press **Left Ctrl + K** or go to **Options → Controls → Key Binds** to open the manager.

## What you can do

- Search by action or category, then edit bindings directly in the list.
- Combine up to four inputs. For example, use **Left Alt + R** for an action that would otherwise share **R** with another binding.
- Choose single press, double press, or hold. Adjust the hold threshold in Erbium's settings.
- Check conflicts before committing to a new layout. For example, the manager can flag two shortcuts that use the same input in overlapping contexts.
- Create shortcuts for chat messages, commands such as `/spawn` on servers that provide it, or redirects to another key combination.

## Which file to install

**Players:** Choose the mod file marked for your Minecraft version and loader, then place it in `mods`. Local key management works in singleplayer and when the server has no Erbium installation.

**Server owners:** Install the corresponding mod in `mods` on a dedicated modded server, or install the Bukkit plugin in `plugins` on a supported Bukkit-based server. Players need the client mod to receive server bindings. They can review the offered bindings, change their keys locally, or disable them.

Server owners can define command and redirect mappings in `config/erbium/server.json`. Commands run as the player and follow the server's permission rules.
