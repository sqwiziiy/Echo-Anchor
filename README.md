# Echo Anchor

**Copyright (C) 2026 sqwiziiy**

Echo Anchor is a Fabric mod for **Minecraft 26.3** and **Java 25+**. Mod ID: `echo_anchor`. Current version: `2.0.0-alpha.1`.

## License

The project is licensed under the GNU General Public License, version 3 only (`GPL-3.0-only`). See [LICENSE](LICENSE) for the full, unmodified license text. No “or later” grant is made.

The included 32×32 item texture, 128×128 icon, and six Ogg cues were generated inside this repository by `tools/generate_assets.py`. The texture pixels are specified directly in that script; the audio is synthesized there and encoded as mono Vorbis. The checked-in assets do not import third-party art or audio. Fabric API is an external build/runtime dependency, not bundled in the mod jar.

## Build and local test

Requirements: Java 25 or newer (the wrapper downloads Gradle 9.8.2).

```sh
./gradlew clean test build stageJar
./gradlew runServer
```

The development server creates its disposable world in `run/`. Test worlds and build outputs are excluded from Git. The packaged jar is `dist/EchoAnchor-2.0.0-alpha.1+mc26.3-fabric.jar`.

For normal play, install Fabric Loader 0.19.5+, the full Fabric API `0.165.0+26.3`, and the mod jar separately. In-game, craft the anchor using the recipe book or use `/give @s echo_anchor:echo_anchor`.

## Current gameplay

Right-click once to record up to 16 seconds, then right-click again to move backwards through the sampled path over 40 server ticks. The server checks collision, unloaded chunks, world border, lava/fire and segment distance. The 45-second cooldown is stored in the save using an absolute timestamp; logout cancels an active trail but preserves cooldown. See [the architecture notes](docs/ARCHITECTURE.md) and [Stage 01.1 test report](docs/TEST_REPORT_STAGE_01_1.md) for implementation and verification limits.
