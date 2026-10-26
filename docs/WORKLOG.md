# Work log — Stage 01

- Read `prompts/DESIGN_BIBLE.md` and `prompts/01_FOUNDATION_AND_GAMEPLAY.md` before implementation.
- Inspected empty project root (only prompt files; `.git` is an empty directory, not a repository). Preserved all existing prompt files.
- Verified official Fabric 26.3 guidance and selected Fabric API 0.165.0+26.3, Loader 0.19.5 and Loom 1.19.3. Current host has Java 27, so wrapper is Gradle 9.8.2 while compiler emits Java 25 bytecode.
- Implemented `Trail` ring buffer; server-authoritative recording and 40-tick reverse movement; collision, swept-box, unloaded-chunk, lava/fire, world-border and per-sample distance checks; absolute-time cooldown save; disconnect/dimension/death/riding/border cleanup; death-event rescue with full-route precheck and bounded 40-tick grace; creative tab item; RU/EN strings; recipe; icon and six generated mono Vorbis cues.
- Initial compile exposed outdated assumptions for Minecraft 26.3 item registration, player level access and `LevelResource`; adapted to actual 26.3 source API. The new creative tab API is `CreativeModeTabEvents` in `creativetab.v1`, not the older itemgroup package.
- Resolved Gradle test runtime by adding JUnit Platform Launcher. The full `./gradlew clean test build stageJar` command passes; 3 trail unit tests pass.
- `./gradlew runServer` reaches `Done` with full Fabric API 0.165.0+26.3 in the dev server. The temporary server uses port 0. Archive test passes and confirms external Fabric API is not nested.
- Remaining evidence limits are recorded in `docs/TEST_REPORT_STAGE_01.md`: no interactive client test, no production-distribution server install, and no end-to-end tests for combat rescue/cooldown/obstruction/multiplayer. Stage 02 remains for polished art, HUD, decoy projection, sound loop/final mix, and in-game client QA.

## Historical Stage 01 note

The package name `dev.echoanchor` mentioned in the initial Stage 01 implementation notes refers only to the pre-Stage 01.1 source layout. Stage 01.1 moved active classes and tests to `com.mentality.echo_anchor`; the mod ID and item namespace remain `echo_anchor`.

## Stage 01.1 — identity and licensing

- Relocated active Java source and tests from the historical `dev.echoanchor` package to `com.mentality.echo_anchor`; retained mod/resource/item namespace `echo_anchor`.
- Set Maven group `com.mentality`, display name `Echo Anchor`, author `sqwiziiy`, SPDX `GPL-3.0-only`, and exact Fabric API version in runtime metadata.
- Added exact official GPLv3 text and documented procedural asset provenance. Expanded ignore rules for local build/world/secret/key files while preserving source, prompts and wrapper.
- Initialized the previously empty `.git` as branch `main`. Stage 01.1 verification is in `docs/TEST_REPORT_STAGE_01_1.md`.
