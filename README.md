# Echo Anchor

**Copyright (C) 2026 sqwiziiy** · Minecraft **26.3** · Fabric · Java **25+** · mod id `echo_anchor` · **GPL-3.0-only**

Echo Anchor records a bounded 16-second movement trail. Use the item again to rewind along that route over two seconds. The server checks the swept path for collisions, unloaded chunks, borders, lava, fire and long gaps. The rewind never restores inventory, health, blocks or other world state. A successful rewind leaves an ephemeral Echo Decoy replaying the recorded path for six seconds. It is a visual projection, not a mob target.

A lethal hit can start a rewind when enough safe route is available. Bypass-invulnerability damage remains lethal. Successful rewinds use a 45-second cooldown persisted in the world save across relogs and restarts.

## Install and play

Use Fabric Loader 0.19.5+, Minecraft 26.3, Java 25+, and Fabric API `0.165.0+26.3`. Fabric API is a required external dependency and is not bundled in the mod JAR. Install `dist/EchoAnchor-2.0.0-beta.2+mc26.3-fabric.jar` in the `mods` folder.

Craft the Echo Anchor using the recipe book or give yourself `echo_anchor:echo_anchor`. Right-click to begin recording, then right-click again to rewind. A translucent player-shaped afterimage follows the rewind, then a decoy replays the route for six seconds. The old `echo_projection` item ID is retained for saved stacks but hidden from creative inventory; it is not a second tool. The compact synchronized timeline appears above the hotbar when active. Press **O** to toggle the HUD and **P** to cycle particles Off / Low / Normal / High; Low also enables reduced-motion particle sizing. These options are stored in `config/echo_anchor/client.properties`.

## Build and verify

```sh
./gradlew clean test build stageJar
python3 tools/assets/validate_assets.py
./gradlew runClient
```

The staged JAR is `dist/EchoAnchor-2.0.0-beta.2+mc26.3-fabric.jar`. See [Stage 02.1 test report](docs/TEST_REPORT_STAGE_02_1.md), [showcase](docs/SHOWCASE.md), and [architecture](docs/ARCHITECTURE.md). Original artwork and seven procedural mono Ogg Vorbis cues can be rebuilt using `python3 tools/assets/generate_assets.py`; details and palette are in [asset pipeline](docs/ASSET_PIPELINE.md) and [asset credits](docs/ASSET_CREDITS.md).
