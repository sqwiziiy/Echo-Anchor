# Stage 02.1 test report

## Build and packaged artifact

Run on 2026-10-26 with the project wrapper, Minecraft 26.3 mappings, and Java 25:

```text
./gradlew clean test build stageJar   BUILD SUCCESSFUL (10 tasks)
python3 tools/assets/validate_assets.py   PASS: 15 RGBA PNGs, 7 mono Vorbis cues, JSON resources, decoded peak range -2.6 to -1.4 dBFS
unzip -t dist/EchoAnchor-2.0.0-beta.2+mc26.3-fabric.jar   PASS: no compressed-data errors
```

The existing JUnit suite reports 5 tests, 0 failures, and 0 errors. The staged JAR is `dist/EchoAnchor-2.0.0-beta.2+mc26.3-fabric.jar` (143,501 bytes, SHA-256 `d06ed5f4e9987d082b9770a9804316bd80b4755740ccace39091d7e121ca242e`). Its metadata identifies `echo_anchor`, version `2.0.0-beta.2`, GPL-3.0-only, Java `>=25`, Minecraft `26.3`, Fabric Loader `>=0.19.5`, Fabric API `0.165.0+26.3`, and the separate main/client entrypoints. The complete `LICENSE` text is included. Fabric API is a dependency, not bundled. Common `EchoProjectionEntity` and client renderer are present; the client-only entrypoint keeps the renderer out of dedicated-server initialization.

The asset contact sheet is [echo-anchor-assets.png](media/echo-anchor-assets.png). The asset validator confirms PNG alpha, OGG decoding and resource JSON; it does not assess in-game shader compatibility.

## Runtime observations

- Fabric dev client launched with Minecraft `26.3`, Java `25`, Fabric Loader `0.19.5`, Fabric API `0.165.0+26.3`, Echo Anchor beta.2, and MCPFabric `0.8.0+26.3`.
- MCPFabric successfully joined the disposable `EchoAnchorQA` single-player world and returned the expected item in the selected hotbar slot. The run used controlled movement and screenshots from the actual game client.
- Movement changed position from `(0.5, 101, 0.5)` to `(-9.60, 101, 9.98)`. After activation, rewind returned the player to `(0.5, 101, 0.5)`. The action bar displayed the rewind and 45-second cooldown messages.
- An actual screenshot, `test-artifacts/mcpfabric/stage021-rewind-ghost.png`, shows the full head, torso, both arms, and legs rendered in violet during rewind. This caught and verified the fix for 26.3's `AvatarRenderState` dispatcher special case.
- An actual screenshot, `test-artifacts/mcpfabric/stage021-decoy-walk.png`, shows the full-body spectral decoy in a walking pose about four seconds into its six-second route playback. MCP entity inspection found one projection during playback and zero after it expired.
- Earlier screenshots `anchor-held.png` and `recording-hud.png` are actual game captures; `docs/media/echo-anchor-assets.png` is an enlarged nearest-neighbor asset contact sheet, not a game capture.
- A dedicated Fabric server using the full API reached `Done` under Java 25 and shut down cleanly. The server loaded the common entrypoint without trying to initialize client-only renderer classes.
- The automatic suite currently covers the five existing trail tests. Fabric GameTest/client GameTest coverage, a second client, shader packs, Sodium/Iris, old-save migration, and a production-install client remain unverified.

See [MCPFABRIC_SETUP_AND_QA.md](MCPFABRIC_SETUP_AND_QA.md) for the isolated install, privilege settings, protocol tools used, and test-environment details.
