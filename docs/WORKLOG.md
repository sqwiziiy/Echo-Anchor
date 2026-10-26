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

## Stage 02 — beta.1 (2026-10-26)

- Split common/server and client source sets. Added synchronized owner HUD phases, client-side compact HUD and local settings, event-driven loop audio, four registered custom particles, animated item art, and a server-synced six-second Echo Decoy Display entity. Decoy is visual-only; mob aggro is not implemented.
- Replaced the old cue with seven original procedural mono 44.1 kHz Vorbis sounds; added English/Russian HUD text, first rewind advancement, projection item, custom particle sprites, HUD glyphs and rebuild/validation scripts.
- `./gradlew clean test build stageJar`: success, 5/5 unit tests passed. `tools/assets/validate_assets.py`: 14 PNGs, 7 Ogg cues and resource JSON passed; measured peaks are −2.6…−1.4 dBFS.
- Dev client initialized and loaded assets/atlases without missing particle sprites; dedicated server reached `Done`. Native-window automation was unavailable, so live world use, the visual HUD and multiplayer behavior remain unverified. See `TEST_REPORT_STAGE_02.md` for the exact manual acceptance list.
- Beta artifact: `dist/EchoAnchor-2.0.0-beta.1+mc26.3-fabric.jar`. GitHub auth remains invalid; local changes are not pushed.


## Stage 02.1

- Replaced the item-display decoy with a bounded, non-interactive full player-model echo renderer and removed the legacy projection token from the creative tab while retaining its saved item ID. Added one reverse afterimage and the six-second route replay.
- Reworked the anchor shard pixel art, generated an enlarged nearest-neighbor asset contact sheet, and documented implementation and QA.
- MCPFabric `0.8.0+26.3` is installed separately and configured for an isolated game directory; its bearer-authenticated localhost bridge was exercised through the official MCP protocol. The Codex CLI entry is registered; desktop-native tool discovery requires a restart.
- Beta.2 checks passed: 5/5 unit tests, full dev client and dedicated server startup with Java 25 and Fabric API `0.165.0+26.3`, asset validation, and staged-JAR archive verification. MCP gameplay verified controlled movement, rewind back to the recorded origin, HUD cooldown, full-body rewind echo, decoy playback and entity cleanup. Screenshots are listed in `docs/TEST_REPORT_STAGE_02_1.md`; remaining multiplayer/shader/production-install checks are stated there.
- Staged build: `dist/EchoAnchor-2.0.0-beta.2+mc26.3-fabric.jar`, 143,501 bytes, SHA-256 `d06ed5f4e9987d082b9770a9804316bd80b4755740ccace39091d7e121ca242e`; the archive includes the full GPL license. GitHub authentication is still invalid; local commit is retained without pushing.

## Stage 02.2 — beta.3

- Removed the full-body rewind afterimage entity; validated server arrival within 0.25 blocks of the recorded origin before spawning the sole forward-playback decoy. Added short-lived route wisps and an owner-local, persistent grayscale post effect with renderer fallback.
- Added the Resonant Alloy and Echo Core recipe chain, icons, RU/EN tooltips, JSON/resource checks and focused origin-completion tests. The final Anchor keeps its existing item ID while its direct recipe is intentionally replaced.
- MCPFabric gameplay completed in the isolated save: craft flow made two alloy ingots, one core and one Anchor; a real mid-rewind capture shows grayscale and zero projection entities; the real arrival returned the player to the exact recording origin and created one decoy. Playback visual, cancellation, off-setting, density, final build and artifact checks are tracked in `docs/TEST_REPORT_STAGE_02_2.md`.

## Stage 02.3 — beta.4

- Upgraded transient trail samples with separate body/head yaw, pitch, vanilla walk phase/speed, and ground/crouch/sprint/swim/fall-fly flags. Replay uses shortest-arc angle interpolation and client humanoid pose states while retaining recorded facing during strafes; interpolation tests cover yaw wrap, head/body separation, pose progression and clamping.
- MCPFabric live route exercised turns, sprint, jump, crouch and fixed-look sideways travel, then completed rewind and ghost playback. Standard player telemetry does not expose body/head yaw independently; this limit and the synthetic numeric pose trace are documented in `docs/TEST_REPORT_STAGE_02_3.md`.
- Installed JEI 31.17.0.94 plus its published config dependencies in the isolated test profile. Verified search, all three recipes, intermediate usage pages, Russian localization and a real alloy → core → Anchor crafting chain. Captured actual client screenshots under `test-artifacts/mcpfabric/`. The temporary test bridge was removed and MCPFabric safety options restored after QA.
- `clean test build stageJar`: passed, 15/15 tests; asset validation passed; dev client without JEI loaded beta.4 resources; dedicated server reached `Done`; archive inspection passed. Beta artifact and checksum are in `docs/TEST_REPORT_STAGE_02_3.md`.
