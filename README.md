# ⏳ Echo Anchor

[🇷🇺 Читать на русском](README_RU.md)

![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-3C8527)
![Fabric](https://img.shields.io/badge/Loader-Fabric-DBD0B4)
![Java 25](https://img.shields.io/badge/Java-25-E76F00)
[![GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-3B57A6)](LICENSE)

**Record your path. Rewind your movement. Leave an echo behind.**

**Echo Anchor** is a time-rewind mod for **Minecraft Java 26.3 (Fabric)**. Craft an ancient artifact using amethyst and an Echo Shard, record up to 16 seconds of movement, and retrace your steps in reverse. When you return, a translucent projection of your player replays the route you took.

[Releases](https://github.com/sqwiziiy/Echo-Anchor/releases) · [Features](#features) · [How to use](#how-to-use) · [Crafting](#crafting) · [Installation](#installation) · [Report a bug](https://github.com/sqwiziiy/Echo-Anchor/issues)

## Features

- **16-second recording:** capture a bounded trail of your movement.
- **Real path rewind:** travel back along the recorded route over approximately **2 seconds** instead of teleporting instantly.
- **ChronoVision:** your world turns grayscale during rewind, then returns to normal.
- **Spectral Echo:** on a successful return, one translucent, player-shaped projection replays the original route for approximately **6 seconds**.
- **Recorded poses:** the projection uses captured body/head direction and supported movement poses, including turns, sprinting, crouching and jumps.
- **Emergency rescue:** eligible lethal damage can trigger a rewind when a valid, safe route exists.
- **45-second cooldown:** retained across reconnects and world/server restarts.
- **Vanilla-inspired crafting:** two new intermediate ingredients, made from existing Minecraft materials. No new ores or structures.
- **Presentation:** animated item, custom particles and sounds, compact HUD, English and Russian localization.
- **Server-authoritative logic:** path validation checks obstacles, dangerous blocks, unloaded chunks, world borders and unsafe gaps.

Echo Anchor rewinds **movement**, not the entire world: it does **not** restore health, inventory, XP, broken blocks or other world state. The projection is visual only; **it does not distract mobs, attack or interact with blocks**.

## How to use

1. Hold an **Echo Anchor** in your main hand.
2. **Right-click** to start recording.
3. Move, turn, jump or run for up to 16 seconds.
4. **Right-click again** while recording to rewind along your captured route.
5. On a successful return to the start, your screen regains its colors and the spectral echo replays your original journey.

If the path becomes unsafe or obstructed, the rewind can stop without creating a projection. The HUD shows the current phase and cooldown.

### Controls

| Key / action | Function |
| --- | --- |
| Right-click (first use) | Start recording |
| Right-click (during recording) | Start rewind |
| **O** | Show / hide the Echo Anchor HUD |
| **P** | Cycle particle density: Off / Low / Normal / High |

Client settings are saved in `config/echo_anchor/client.properties`, including `rewindGrayscale=true` to enable the grayscale effect.

### Obtain the item

Craft it in a crafting table, or use this command with cheats enabled:

```mcfunction
/give @s echo_anchor:echo_anchor
```

The legacy `echo_anchor:echo_projection` ID is retained for existing saved items, but is hidden from the normal Creative inventory. It is not a separate gameplay tool.

## Crafting

All three recipes use a **crafting table**. They also appear in compatible recipe viewers such as JEI (optional). You do not need to find any new ore or structure, but the **Echo Shard** comes from an Ancient City.

### 1. Resonant Alloy Ingot ×2

```text
A C A
R I R
. . .
```

`A` Amethyst Shard · `C` Copper Ingot · `R` Redstone Dust · `I` Iron Ingot

### 2. Echo Core ×1

```text
A M A
G E G
. P .
```

`A` Amethyst Shard · `M` Resonant Alloy Ingot · `G` Gold Nugget · `E` Echo Shard · `P` Ender Pearl

### 3. Echo Anchor ×1

```text
A M A
C O C
. K .
```

`A` Amethyst Shard · `M` Resonant Alloy Ingot · `C` Copper Ingot · `O` Echo Core · `K` Clock

`.` means an empty crafting slot. The original simple Echo Anchor recipe has been replaced by this progression.

## Installation

**Requirements**

| Component | Version |
| --- | --- |
| Minecraft Java Edition | **26.3** |
| Mod loader | **Fabric Loader 0.19.5+** |
| Fabric API | **0.165.0+26.3** (required, separate JAR) |
| Java | **25+** |
| Echo Anchor | **2.0.0-beta.5** source version |

1. Install Fabric Loader for Minecraft 26.3.
2. Install **Fabric API 0.165.0+26.3**.
3. Download Echo Anchor from [GitHub Releases](https://github.com/sqwiziiy/Echo-Anchor/releases) when a release is available.
4. Put the Echo Anchor JAR in the `mods/` directory, alongside Fabric API. Install on **both client and server** for multiplayer.
5. Remove older Echo Anchor JARs before starting Minecraft. Back up worlds before updating a beta build.

JEI is **optional**; MCPFabric is a development/test tool, not a required dependency.

## Compatibility and beta status

The current source is **2.0.0-beta.5 for Minecraft 26.3 only**. Check the [Releases page](https://github.com/sqwiziiy/Echo-Anchor/releases) for downloadable builds; until a release is available, you can build from source.

| Feature / environment | Status |
| --- | --- |
| Minecraft 26.3 + Fabric API | Development client/server startup tested |
| Basic recording and rewind | Tested in an isolated Minecraft test world |
| Spectral player model and spawning | Visually checked in-game |
| Continuous echo playback movement | **Not fully verified** |
| Two-player multiplayer effects | **Not verified** |
| Sodium / Iris / shader packs | **Not verified** |
| Minecraft 1.21.11 / 1.21.1 / 1.20.1 | **Not supported yet** |

This is a **beta**, not a stable 1.0 release. Please use a backup/test world and report reproducible bugs in [Issues](https://github.com/sqwiziiy/Echo-Anchor/issues).

## Build from source

Use **JDK 25+** and the included Gradle Wrapper:

```bash
./gradlew clean test build stageJar
```

The distributable JAR is staged in `dist/`. To create a new beta tag and GitHub prerelease through CI, open **Actions → Release → Run workflow** on `main`. The same run builds/tests the exact commit, verifies the JAR, creates the version tag and release, and attaches the JAR and SHA-256 checksum. If an existing GitHub Release is published manually, the workflow can build and attach its assets instead. Normal pushes to `main` never publish a release. The Modrinth upload runs only after its project ID and token are configured. Release notes for the next version are maintained in `.github/release-notes.md`.

- **Mod ID:** `echo_anchor`
- **Java package:** `com.mentality.echo_anchor`
- **License:** [GNU GPL-3.0-only](LICENSE)

## Credits and license

**Project direction and gameplay testing:** [sqwiziiy](https://github.com/sqwiziiy).

**Development disclosure:** significant portions of the implementation and procedural game assets were created with the assistance of OpenAI Codex under the project author's direction, testing and review.

Source code and original assets are distributed under **[GNU GPL-3.0-only](LICENSE)**. Minecraft is a trademark of Mojang Studios; this is an independent fan-made mod and is not affiliated with Mojang Studios, Microsoft or Fabric.

© 2026 sqwiziiy.
