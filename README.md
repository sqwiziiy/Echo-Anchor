# Echo Anchor

**Copyright (C) 2026 sqwiziiy** · Minecraft **26.3** · Fabric · Java **25+** · mod id `echo_anchor` · **GPL-3.0-only**

Echo Anchor records a bounded 16-second movement trail. Use the item again to rewind along that route over two seconds. The server checks the swept path for collisions, unloaded chunks, borders, lava, fire and long gaps. The rewind never restores inventory, health, blocks or other world state. A successful rewind leaves an ephemeral Echo Decoy replaying the recorded path for six seconds. It is a visual projection, not a mob target.

A lethal hit can start a rewind when enough safe route is available. Bypass-invulnerability damage remains lethal. Successful rewinds use a 45-second cooldown persisted in the world save across relogs and restarts.

## Install and play

Use Fabric Loader 0.19.5+, Minecraft 26.3, Java 25+, and Fabric API `0.165.0+26.3`. Fabric API is a required external dependency and is not bundled in the mod JAR. Install the released Echo Anchor JAR in the `mods` folder on both the client and server. The beta.5 candidate is `dist/EchoAnchor-2.0.0-beta.5+mc26.3-fabric.jar`.

Use a crafting table and the recipe book to make the Anchor. The three recipes unlock as you acquire Iron Ingots, Ancient City Echo Shards, and an Echo Core respectively. The survival chain uses only vanilla materials plus two new stackable components:

| Result | Shaped ingredients (3×3) |
| --- | --- |
| 2 Resonant Alloy Ingots | Amethyst Shard · Copper Ingot · Amethyst Shard / Redstone · Iron Ingot · Redstone |
| 1 Echo Core | Amethyst Shard · Resonant Alloy Ingot · Amethyst Shard / Gold Nugget · Echo Shard · Gold Nugget / empty · Ender Pearl · empty |
| 1 Echo Anchor | Amethyst Shard · Resonant Alloy Ingot · Amethyst Shard / Copper Ingot · Echo Core · Copper Ingot / empty · Clock · empty |

The last recipe intentionally replaces the old direct recipe, while keeping the `echo_anchor:echo_anchor` item ID. Right-click to begin recording, then right-click again to rewind. The world becomes grayscale during the reverse trip; when the server confirms arrival at the recorded origin, normal color returns and one translucent player-shaped decoy replays the route for six seconds. The decoy tracks the recorded body and head yaw independently, pitch, movement animation and crouching/swimming/fall-flying pose; intentional strafing and backward movement retain the player's recorded facing. Attacks, block breaking, hand swings and held-item/equipment rendering are not replayed. Only a small particle trail accompanies the actual player during rewind. The old `echo_projection` item ID is retained for saved stacks but hidden from creative inventory; it is not a second tool. The compact synchronized timeline appears above the hotbar when active. Press **O** to toggle the HUD and **P** to cycle particles Off / Low / Normal / High; Low also enables reduced-motion particle sizing. `rewindGrayscale=true` controls the local black-and-white effect. These options are stored in `config/echo_anchor/client.properties`.

Echo Anchor `2.0.0-beta.5` targets Minecraft 26.3 only. JEI is optional and was used only in the isolated test profile to verify recipes; it is not required by the mod. MCPFabric is a development-only QA tool and is not bundled or required. Multiplayer and shader compatibility have not been verified for this beta. Source and issue tracker: [GitHub](https://github.com/sqwiziiy/echo-anchor). This project uses Codex-assisted code implementation and asset generation; the original game design and playtesting were supplied by sqwiziiy. See [asset credits](docs/ASSET_CREDITS.md) and the [Stage 03 test report](docs/TEST_REPORT_STAGE_03.md). Licensed under GPL-3.0-only.

## Build and verify

```sh
./gradlew clean test build stageJar
python3 tools/assets/validate_assets.py
./gradlew runClient
```

The staged JAR is written to `dist/`. See [release notes](docs/RELEASE_NOTES_BETA_5.md), [release checklist](docs/RELEASING.md), [test report](docs/TEST_REPORT_STAGE_03.md), [showcase](docs/SHOWCASE.md), and [architecture](docs/ARCHITECTURE.md). Original artwork and seven procedural mono Ogg Vorbis cues can be rebuilt using `python3 tools/assets/generate_assets.py`; details and palette are in [asset pipeline](docs/ASSET_PIPELINE.md) and [asset credits](docs/ASSET_CREDITS.md).
