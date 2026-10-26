# Stage 03 test report — 2026-10-26

## Source and environment

- Baseline verified: local `main` at beta.4 commit `67536ad2b9ea49257163d6968d75b2c0a860515b`; remote `origin/main` was `f2fe686101249b60ed7941b0b8cfd12be9995f33`. Local `main` contained the Stage 02.1–02.3 commits ahead of remote. The remote is private.
- Stage 03 local commit: `df0884b6437c0d372cdcd23fbab0d70a22b77678`. Push was not possible: SSH reported `Permission denied (publickey)` and no GitHub CLI login is active. No tag or release was created.
- Candidate target: Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.165.0+26.3, Java 25, JEI 31.17.0.94 in an isolated client. MCPFabric was enabled only in that ignored QA profile.
- GPU/client: Linux, OpenGL 4.6, AMD Radeon RX 6600 XT; single-player integrated server. MCPFabric bridge operated against `run/mcpfabric-test`.
- Test assets and saves are local-only in ignored `test-artifacts/` and `run/`; there are no real screenshots staged in Git.

## Fix investigated

Beta.4 set Minecraft 26.3 `AvatarRenderState.speedValue` to the recorded walk animation speed. The actual 26.3 `HumanoidModel.setupAnim` divides limb swing rotations by `speedValue`; at rest this resulted in zero divided by zero and non-finite arm/leg rotations. Beta.5 keeps the vanilla divisor at `1.0F`, clamps invalid walk speed, and explicitly clears spectator model state for the replay. `TrailTest` now covers the finite idle pose input and invalid walk-speed case.

## Automated local checks

- `./gradlew --no-daemon clean test build stageJar` — passed. JUnit XML: 2 suites, 16 tests, 0 failures, 0 errors, 0 skipped.
- `python3 tools/assets/validate_assets.py` — passed: 18 RGBA PNGs, 7 mono Vorbis cues, JSON resources and decoded audio peak range.
- `unzip -t dist/EchoAnchor-2.0.0-beta.5+mc26.3-fabric.jar` — passed, no compressed-data errors. The release validator confirmed identity `echo_anchor`, version, `GPL-3.0-only`, Minecraft 26.3, Java >=25, required Fabric API `0.165.0+26.3`, one runtime JAR and no JEI/MCPFabric/test payload.
- Artifact: 156,712 bytes; SHA-256 `c9e62a9ffc5b2aeef556604f9b37fdb59c551f131ffa181e949ea81415c2b510`.
- Python syntax checks for release helpers and PyYAML 6.0.3 parse of `.github/workflows/release.yml` — passed; confirmed only `release: published` trigger and no `push` publisher. GitHub's own workflow validator/Actions run has not run.
- `./gradlew --no-daemon runServer --args='--nogui'` — passed on Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.165.0+26.3 and Java 25. Dedicated server reached `Done` with beta.5 loaded on `127.0.0.1:25572`; generated only `run/stage03-dedicated` test world and was stopped. No JEI/MCPFabric in that server. No mod-attributable errors were found in its startup log.

## MCPFabric gameplay observations

- Isolated client booted with Minecraft 26.3, Fabric API and JEI; the beta.5 candidate loaded. The player inventory contained `echo_anchor:echo_anchor`.
- Successful test route logs showed record start, “Перемотка по вашему следу…”, “Перемотка завершена. Перезарядка: 45 с”, and exactly one `echo_anchor:echo_projection` immediately afterward. Isolated third-person captures were made by applying the ordinary in-game invisibility effect to the local player in the disposable QA world; the projection itself was not edited. `stage03-beta5-ghost-isolated-view-a.png` and `stage03-beta5-ghost-isolated-view-b.png` show the separate translucent violet full-body projection with head, torso, both arms and legs in daylight. These were not verified as distinct front/side/back camera angles. `stage03-beta5-ghost-walk-candidate.png` was captured after a 12-tick sprint command and shows asymmetric arm pose, but the server-side position query did not change between the immediately adjacent reads. Therefore the screenshot is retained as a candidate animation frame; **actual continuous playback movement is not counted as verified**.
- `stage03-beta5-initial.png` shows the beta.5 Anchor in first person. JEI recipe evidence from beta.4 is in `stage023-jei-*.png`; recipes/resources were not changed for beta.5.
- Prior beta.4 captured frames show the missing-limbs regression but don't count as beta.5 verification. No claim is made that turning, strafing, jump pose, sneak pose, darkness, obstruction abort, or cleanup on death/dimension/disconnect/reload has passed in beta.5.
- RU/EN labels, cooldown persistence after restart, obstruction abort/cleanup, second-client multiplayer and shader on/off were not rerun as part of this stage. Multiplayer and shader compatibility remain unverified. A real gameplay test on the dedicated server was not performed; only dedicated-server startup and mod loading were verified.

## Release automation status

- `.github/workflows/release.yml` and helper scripts are present locally; trigger is only `release.published`, pinned event tag is checked against Gradle and Fabric metadata, Java 25 build/tests/assets run before upload, and same-name remote assets/versions are hash checked.
- Local CI workflow has not run on GitHub. No GitHub Release or release tag was created. Modrinth project ID and secret are absent; no Modrinth version exists. GitHub repo visibility remains private.

## Release gate

**Partially visually verified; beta.5 remains a local release candidate, not a verified release.** The daylight screenshots show all four limbs, but distinct front/side/back camera views, continuous chronological playback, an unambiguous walking frame, and darkness/cleanup/abort cases were not proven. Complete those checks before publishing a tag/release. Never claim Modrinth publication until a real Action run and version link exist.
