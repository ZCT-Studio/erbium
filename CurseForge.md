# Erbium

Erbium adds a searchable keyboard and mouse binding manager to Minecraft Java Edition. It also provides optional server bindings through its dedicated server mod and Bukkit plugin.

## Client mod

Install the mod JAR in the client's `mods` folder. Choose a file whose version and loader tags match your installation. Press **Left Ctrl + K**, or open **Options → Controls → Key Binds**.

In the manager, search for an action such as **Jump**, select its binding, and enter a new key or a combination of up to four inputs. Choose a single press, double press, or hold and use the conflict indicators to find competing bindings. Custom entries can send chat messages, run commands, or redirect inputs. For example, a redirect can make **R** send the **Space** input.

Local bindings need only the client mod.

## Bukkit plugin

Install the plugin JAR in `plugins` on a supported Bukkit-based server, such as Spigot, Paper, Purpur, or Folia. Check each file's Minecraft version tags. On a dedicated modded server, use the corresponding Erbium mod in `mods`.

Server owners can offer mappings through `config/erbium/server.json`. For example, an **F9** binding can run a server command using the player's existing permissions. Plugins can also register bindings with the server API and receive press and release events that identify the player.

Players install the Erbium client mod to receive these bindings. They can review what the server offers, choose different keys, or disable individual bindings locally.
