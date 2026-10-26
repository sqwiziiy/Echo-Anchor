# Stage 02 test report

Date: 2026-10-26. Target: Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.165.0+26.3, Java 25, Gradle 9.8.2, Loom 1.19.3.

## Automated build and unit tests

Command:

```sh
./gradlew clean test build stageJar
```

Result: **BUILD SUCCESSFUL**, exit code 0; 10 Gradle tasks executed. The JUnit report lists **5 tests, 0 failures, 0 errors, 0 skipped** in `TrailTest`: chronological storage/reverse sampling, ring buffer bound, bad indexes, clamped sampling/immutable snapshot, and interpolation used by decoy playback.

Asset validation:

```sh
python3 tools/assets/validate_assets.py
```

Result: **Validated 14 RGBA PNGs, 7 mono Vorbis cues and JSON resources.** The audio checks require Vorbis, mono, 44.1 kHz and short durations, and measure decoded sample peaks. All seven Ogg files were generated using the checked-in procedural pipeline; decoded peaks range from −2.6 to −1.4 dBFS (no clipping).

JAR inspection:

```sh
jar tf dist/EchoAnchor-2.0.0-beta.1+mc26.3-fabric.jar
```

Result: JAR contains the `com/mentality/echo_anchor` common and client classes and generated mod resources. No `dev/echoanchor` classes or `net/fabricmc/fabric/api` classes are present; Fabric API remains an external dependency. Staged JAR size: 121 KB (SHA-256 `5e3b0fcca2b19b098a68c3f1c7976c0379800efb6d8a12dc581d0f9e97821cb9`).

## Runtime startup checks

- `./gradlew runClient` started Minecraft 26.3 on Java 25 with Fabric Loader 0.19.5 and Fabric API 0.165.0+26.3. OpenAL initialized; all atlases completed loading. After fixing the 26.3 particle atlas naming/source, the client log had no missing particle sprite warning and no Echo Anchor missing-resource/sound warning.
- `./gradlew runServer --args='--nogui'` loaded 44 mods and reached `Done` without loading the client entrypoint. It saved and shut down normally.
- The dev client's unauthenticated placeholder account logged expected Microsoft/Realms HTTP 401 messages; these did not stop the title client or resource reload.
- The game window was created through Wayland, but this session's computer-use inventory exposed no native app windows. I could not capture or inspect a screenshot, enter a world, use the item, exercise multiplayer, or confirm the HUD and decoy visually. No screenshots/video are included.

## Not exercised in-game

The following remain manual multiplayer/singleplayer acceptance checks; no test result is claimed for them:

1. Craft/give an Echo Anchor, start recording, wait, and right-click to verify the live 40-tick rewind, HUD progress, loop stop and decoy replay.
2. Use two authenticated players nearby to check that both see world effects/sounds while only the owner receives the HUD.
3. Attempt a blocked/lava/unloaded path and verify safe cancellation, then verify rescue from lethal fall and bypass damage.
4. Disconnect/rejoin, restart the save, cross dimensions, die and test decoy cleanup/cooldown persistence.
5. Check reduced-motion controls in a visually observed game client.

Auth for the existing GitHub account remains invalid after `env -u GH_TOKEN -u GITHUB_TOKEN gh auth status`; no private repository was created and nothing was pushed. The local project history was not rewritten.
