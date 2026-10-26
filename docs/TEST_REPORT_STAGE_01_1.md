# Stage 01.1 test report

Date: 2026-10-26

## Changes verified

- Canonical identity: mod ID and item namespace remain `echo_anchor`; Java classes/tests moved to `com.mentality.echo_anchor`; Maven group is `com.mentality`; metadata display name is `Echo Anchor`; authors is `sqwiziiy`.
- `fabric.mod.json` declares `GPL-3.0-only` and exact external dependency `fabric-api: 0.165.0+26.3`. Fabric API is not nested in the mod JAR.
- Root `LICENSE` is byte-for-byte equal to the official GNU GPL Version 3 (29 June 2007) text retrieved from `https://www.gnu.org/licenses/gpl-3.0.txt` (35,149 bytes).
- The 32×32 item texture and 128×128 icon are pixel data specified by `tools/generate_assets.py`; all six Ogg cues are synthesized by the same checked-in script and encoded with ffmpeg. No third-party media source was found in the assets or generator. No external media license is claimed.
- `.gitignore` excludes Gradle/build outputs, local test worlds/logs, `dist/`, IDE caches, environment files and common key/credential formats. Gradle wrapper files, prompts, sources, resources and tests remain eligible for Git.

## Commands and results

- `./gradlew clean test build stageJar` — **BUILD SUCCESSFUL** on Java 27 / Gradle 9.8.2, compiling Java 25 bytecode; 3 tests, 0 failures/errors.
- `./gradlew runServer` — **development dedicated server reached `Done`** on Minecraft 26.3 with Fabric Loader 0.19.5 and full Fabric API 0.165.0+26.3 (44 mods). No entrypoint/registry-freeze/mixin error appeared. Uses temporary `run/world` and port 0.
- `cmp -s LICENSE /tmp/echo-anchor-GPL-3.0.txt` — exact match.
- JSON parsing — all resource JSON files parsed successfully.
- `unzip -t dist/EchoAnchor-2.0.0-alpha.1+mc26.3-fabric.jar` — no archive errors.
- Jar listing confirms `com/mentality/echo_anchor/...`, metadata, recipe, models, RU/EN strings and six Ogg cues. No `dev/echoanchor/...` classes remain.
- Git safety audit: `.gradle/`, `build/`, `dist/` and `run/` are ignored; the tracked-file list contains source, tests, assets, docs, prompts and wrapper only. `git diff --cached --check` passes. Local commit and remote authorization status are reported in the task completion response.

## Remaining gameplay limits

No graphical client, crafting interaction, real trail rewind, remote-player view, combat rescue, collision interruption, cooldown-after-rewind, or multiplayer scenario was run. The existing 3 unit tests cover the bounded trail buffer and sample ordering; the dedicated server check validates startup and registrations only. The historical Stage 01 report documents the same client/gameplay limits in more detail.

## Artifact

`dist/EchoAnchor-2.0.0-alpha.1+mc26.3-fabric.jar` is generated locally by `stageJar`; `dist/` is intentionally ignored by Git. The exact size and SHA-256 are reported in the task completion response.
