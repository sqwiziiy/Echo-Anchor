# Stage 01 test report

Date: 2026-10-26

## Completed checks

- `./gradlew clean test build stageJar` — **BUILD SUCCESSFUL** on Java 27 / Gradle 9.8.2; Java compiler release set to 25. The 3 JUnit tests pass (0 failures): chronological/reverse sampling, hard 320-sample cap, and invalid index bounds.
- `./gradlew runServer` — development dedicated server started on Minecraft 26.3 with Fabric Loader 0.19.5 and full Fabric API 0.165.0+26.3. It loaded 44 mods, generated/opened the isolated `run/world`, and reached `Done`. No mod entrypoint, registry-freeze, mixin, or datapack parsing error appeared. Test server uses ephemeral port 0 to avoid host port conflicts.
- Resource JSON parse — all files under `src/main/resources` parse as JSON.
- Sound assets — all six Ogg files probe as mono Vorbis at 22,050 Hz.
- JAR validation — `unzip -t dist/EchoAnchor-2.0.0-alpha.1+mc26.3-fabric.jar` reports no errors. Jar contains `fabric.mod.json`, item class/model, RU/EN strings, recipe, icon and six Ogg files. Fabric API is declared as an external dependency and is not nested in the jar.

## Not exercised in this environment

- No graphical Minecraft client session was available, so item appearance in game, creative-tab display, client login, player-visible HUD, remote-player interpolation, and the requested 15-block in-game rewind timing were not manually verified.
- The dedicated test used Loom's development launch classpath rather than installing the packaged production jar into an independent Fabric server distribution. The production jar's archive/metadata were inspected, but a production-server install test was not completed.
- Startup parsed the bundled data pack without reporting errors, but the recipe was not craft-tested through a player/recipe-book interaction. `ALLOW_DEATH` rescue, lethal-source exclusions, collision obstruction, cooldown persistence after an actual rewind, and multiplayer isolation were not simulated end-to-end.
- Existing automated tests cover the pure trail buffer only. Additional game-level test fixtures are needed before treating combat rescue, packet behavior, client rendering, and world-change edge cases as release-verified.

## First manual client check

Install Fabric Loader 0.19.5+, Fabric API 0.165.0+26.3 and the packaged jar in a disposable 26.3 instance. In a flat test world, use `/give @s echo_anchor:echo_anchor`, run `/gamemode survival`, hold the item in main hand, right-click, walk 15 blocks, wait at least 30 ticks, then right-click again. The server should move the player back along the sampled path over roughly 2 seconds. Repeat after placing a wall or lava across the path; rewind should stop before the unsafe segment. Observe from a second client to verify remote movement/particles.
