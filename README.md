# Paper2026Showcase

[![Build](https://github.com/VeX4eto477711/Paper2026Showcase/actions/workflows/build.yml/badge.svg)](https://github.com/VeX4eto477711/Paper2026Showcase/actions/workflows/build.yml)
[![Java 21](https://img.shields.io/badge/Java-21-blue)](https://openjdk.org/projects/jdk/21/)
[![Paper 1.21.9–26.3+](https://img.shields.io/badge/Paper-1.21.9%E2%80%9326.3%2B-orange)](https://papermc.io/)
[![Folia](https://img.shields.io/badge/Folia-supported-6f42c1)](https://papermc.io/software/folia)
[![Website](https://img.shields.io/badge/Website-vex--plugins--site-2ea44f)](https://vex-plugins-site-1.onrender.com/)
[![Discord](https://img.shields.io/badge/Discord-join-5865F2)](https://discord.gg/yHrpfWvezu)

A Java 21 plugin for Paper and Folia. It demonstrates display entities, item data components, native dialogs, MiniMessage sprites, and a floating world-space menu. It uses no NMS or runtime dependencies.

## Features

- Interactive dialog hub and relic form.
- Gaze-driven 3D menu with tabs, category filters, and action cards.
- Four themed pedestals with rotating item displays and particle effects.
- Vanilla item sprites and player-head previews in chat, the action bar, and a boss bar.
- Forged relic, crown, orb, and player-head items using Paper data components.
- Player-owned display cleanup and global entity cleanup.

## Visual Showcase

![Floating world interface](docs/media/world-ui.gif)

![Dialog hub](docs/media/menu-hub.png)

![Relic form](docs/media/dialog-form.png)

![Display pedestal](docs/media/pedestal.png)

![Sprite preview](docs/media/sprites.png)

## Requirements

- Java 21
- Paper 1.21.9 or newer, or Folia
- Maven 3.9+

## Build

```shell
git clone https://github.com/VeX4eto477711/Paper2026Showcase.git
cd Paper2026Showcase
mvn clean package
```

The plugin jar is created at `target/Paper2026Showcase-1.0.0.jar`. Install it in the server's `plugins/` directory. Paper API is provided by the server.

## Commands & Permissions

All commands have no permission requirement. `/p26` and `/modern` are aliases for `/showcase` and accept the same subcommands.

| Command | Description | Availability |
| --- | --- | --- |
| `/showcase`, `/p26`, `/modern` | Open the dialog hub | Players |
| `/showcase menu` | Open the dialog hub | Players |
| `/showcase dialog` | Open the relic form | Players |
| `/showcase worldui` | Toggle the floating menu | Players |
| `/showcase item` | Get the relic, crown, and orb | Players |
| `/showcase pedestal [title]` | Spawn a pedestal | Players |
| `/showcase sprites` | Send the sprite and head preview | Players |
| `/showcase clear` | Clear your HUD, previews, and entities | Players |
| `/showcase clear all` | Clear tracked entities and previews | Any sender |

## Project Structure

- `command` — Paper Brigadier command registration and routing.
- `dialog` — Paper Dialog API and Adventure components.
- `worldui` — `TextDisplay` and `ItemDisplay` HUD, entity schedulers, and player input events.
- `items` — Paper item data components.
- `sprites` — MiniMessage sprite tags, Adventure boss bars, and scheduled previews.
- `display` — display entities, transformations, and Folia entity schedulers.
- `util` — persistent data containers and MiniMessage text helpers.

## Links

- [Source repository](https://github.com/VeX4eto477711/Paper2026Showcase)
- [Website](https://vex-plugins-site-1.onrender.com/)
- [Discord](https://discord.gg/yHrpfWvezu)

## More Plugins

Other Minecraft plugins by [VeX4eto](https://vex-plugins-site-1.onrender.com/):

| Plugin | Focus | Download |
| --- | --- | --- |
| **VexIcon** | 2D chat sprites, custom heads, and tab icons with no resource pack (`1.21.9–26.3+`) | [SpigotMC](https://www.spigotmc.org/resources/vexicon-2d-chat-emojis-custom-heads-tab-zero-pack-1-21-9-26-3.141070/) |
| **VexRPG Items** | Custom RPG items with 57 attributes and 15 active spells (`1.21+`) | [SpigotMC](https://www.spigotmc.org/resources/vexrpg-items-57-attributes-15-spells-1-21.141055/) |
| **VexCombatCore** | Combat tagging and PvP rules manager (`1.21.3–26.3+`) | [Modrinth](https://modrinth.com/plugin/vexcombatcore) · [SpigotMC](https://www.spigotmc.org/resources/vexcombatcore-ultimate-combat-pvp-manager-1-21-3-26-3.140502/) |
| **UltraAFK** | AFK management and server lag optimizer | [Modrinth](https://modrinth.com/plugin/ultraafk-anti-lag-optimizer) · [SpigotMC](https://www.spigotmc.org/resources/ultraafk-anti-lag-optimizer-9.140188/) |
| **InfiniteVillagerTrades** | Unlimited villager trades without restock limits | [SpigotMC](https://www.spigotmc.org/resources/infinitevillagertrades.131851/) |

All projects and support links: [Website](https://vex-plugins-site-1.onrender.com/) · [Discord](https://discord.gg/yHrpfWvezu)
