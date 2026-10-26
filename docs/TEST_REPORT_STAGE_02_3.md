# Stage 02.3 QA report — beta.4

Date: 2026-10-26  
Minecraft: 26.3 · Fabric Loader 0.19.5 · Fabric API 0.165.0+26.3 · Java 25

## Implementation checked

Trail samples stay transient and bounded to 320 entries. They record position, body and head yaw separately, pitch, vanilla walk animation position and speed, and on-ground/crouch/sprint/swim/fall-fly flags. Playback interpolates position and animation, uses shortest-arc yaw interpolation, and keeps the recorded facing independent of travel direction. The server owns samples and synchronized projection state; the full humanoid renderer remains client-only. No JEI or MCPFabric code is included in the mod.

Replay pose support includes walking/running, crouching, swimming and fall-flying; jump/fall motion follows recorded positions. Attacks, block breaking, hand swings, held items, equipment, sleeping, and exact fluid/crawl transitions are not replayed. Swimming/fall-flying renderer states are implemented but were not separately exercised in the live route.

## Automated and launch checks

- `clean test build stageJar`: passed; 15/15 unit tests passed, including yaw wrap, body/head separation, fixed-look sideways travel, discrete pose selection and interpolation bounds.
- `tools/assets/validate_assets.py`: passed; 18 RGBA PNGs, seven mono Vorbis cues, JSON resources, and audio peak range −2.6 to −1.4 dBFS.
- Dedicated Fabric server: reached `Done` and saved all dimensions cleanly.
- Fabric dev client without JEI: started Minecraft 26.3 with beta.4 and Fabric API; Echo Anchor resources and atlases loaded. JEI was absent from the loaded-mod list. This was a startup smoke check, not a second gameplay route. The log emitted a benign missing `build/resources/client` classpath warning; resource loading and atlas creation completed.
- Staged archive: `unzip -t` passed; includes `LICENSE` and `fabric.mod.json`. JEI and MCPFabric are absent. Release file: `dist/EchoAnchor-2.0.0-beta.4+mc26.3-fabric.jar`, 156,514 bytes, SHA-256 `5c68a09439deb951ac98447e7010c9151056e36a770ce2229c3fa1eb9411bd01`.

## MCPFabric live gameplay

Tests were performed in the disposable `EchoAnchorQA` save using Minecraft 26.3, the beta.4 project client, and MCPFabric 0.8.0+26.3. The route included forward travel, turns through 90° and 180°, sprinting, a jump, crouching and sideways movement while holding the look direction. The MCPFabric player trace exposes one look yaw and pitch, not separate body/head yaw values; the latter are verified by the dedicated interpolation tests and the recorded server fields, not claimed as separately measured live telemetry.

Rewind completed successfully and the route replay produced the translucent humanoid projection. Captures show the replay during and after its pass. The actual run exercised turn changes, sprint, jump/fall sample, crouch, and sideways travel. Swimming and fall-flying were not included in this route.

The following is a saved deterministic pose trace from the focused unit-test vectors (angles in degrees; synthetic sample indexes, not live player telemetry):

| Sample/index | Position X | Body yaw | Head yaw | Pitch | Pose / result |
| --- | ---: | ---: | ---: | ---: | --- |
| Wrap A, `t=0` | 0.0 | 359° | 350° | 10° | start sample |
| Wrap midpoint, `t=0.5` | 0.0 | 0° | 0° | 0° | shortest arc across zero |
| Wrap B, `t=1` | 0.0 | 1° | 10° | −10° | end sample |
| Head-look midpoint, `t=0.5` | 0.0 | 30° | 60° | 0° | body stays fixed as head turns 30°→90° |
| Fixed-look strafe, `t=0.5` | 0.5 | 90° | 90° | 0° | position moves while facing remains 90° |
| Pose transition, `t=0.49` | 0.0 | 0° | 0° | 0° | grounded; walk phase 2.98, speed 0.494 |
| Pose transition, `t=0.51` | 0.0 | 0° | 0° | 0° | sprinting + crouching; walk phase 3.02, speed 0.506 |

The live route trace itself recorded the observed look-yaw and movement milestones (45° forward, 0° turn, 180° turn/sprint/jump/crouch, and 90° fixed-look strafe). MCPFabric does not expose the separate server body-yaw/head-yaw values in its standard player telemetry, so the table above is deliberately identified as test-vector output rather than live capture.

## JEI recipe and crafting QA

Installed the official [JEI 31.17.0.94 Fabric build for Minecraft 26.3](https://modrinth.com/mod/jei/version/BHDdN3A7), with its required MezzConfig 0.6.9 and optional MezzConfig GUI 0.6.2, into `run/mcpfabric-test/mods/`. This is a test profile only; the project dependencies, Fabric metadata and release archive do not depend on JEI.

JEI search returned all three Echo Anchor items. The recipe and usage pages showed the complete chain and quantities:

| Recipe | Pattern, top to bottom | Output |
| --- | --- | --- |
| Resonant Alloy | `ACA` / `RIR` / blank | 2 ingots |
| Echo Core | `AMA` / `GEG` / ` P ` | 1 core |
| Echo Anchor | `AMA` / `COC` / ` K ` | 1 Anchor |

JEI's alloy usage page listed Echo Core, and the core usage page listed Echo Anchor. The final Anchor recipe page displayed both Resonant Alloy and Echo Core as ingredients. The three items were then crafted in the in-game crafting table, not spawned as outputs: two alloy ingots, one core (consuming one alloy), and one Anchor (consuming the remaining alloy and core). The final client inventory showed one crafted Anchor.

The Russian-language recipe page rendered the translated “Создание” category and the final inventory displayed “Якорь эха”. For direct JEI item-grid access and language selection, a temporary QA-only MCPFabric bridge extension was used in the isolated test profile because the standard widget listing omits JEI's custom-drawn grid. The extension was outside the project and is not part of beta.4. After QA, the profile was restored to the published MCPFabric jar and its UI-control/command options were disabled.

The recipe screens showed readable ingredient/result icons and populated grids in both locales; no missing-texture or raw `item.echo_anchor.*` key appeared in the captured views. Vanilla recipe-book unlock state was not separately varied, since this pass validated JEI's own recipe display and actual table crafting.

## Real MCPFabric screenshots

All images below are captures from the running Minecraft client via MCPFabric, saved under `test-artifacts/mcpfabric/`.

- [Crafting table with JEI browser](../test-artifacts/mcpfabric/stage023-jei-crafting-table.png)
- [JEI search for Echo Anchor items](../test-artifacts/mcpfabric/stage023-jei-echo-anchor-search.png)
- [Resonant Alloy recipe](../test-artifacts/mcpfabric/stage023-jei-resonant-alloy-recipe.png)
- [Echo Core recipe](../test-artifacts/mcpfabric/stage023-jei-echo-core-recipe.png)
- [Echo Anchor recipe](../test-artifacts/mcpfabric/stage023-jei-echo-anchor-recipe.png)
- [Alloy usage in JEI](../test-artifacts/mcpfabric/stage023-jei-alloy-usage.png)
- [Core usage in JEI](../test-artifacts/mcpfabric/stage023-jei-core-usage.png)
- [Russian Echo Anchor recipe](../test-artifacts/mcpfabric/stage023-jei-echo-anchor-recipe-ru.png)
- [Crafting chain result in inventory](../test-artifacts/mcpfabric/stage023-craft-chain-result.png)
- [Ghost replay during rewind](../test-artifacts/mcpfabric/stage023-ghost-replay-mid.png)
- [Ghost replay later in its pass](../test-artifacts/mcpfabric/stage023-ghost-replay-late.png)

## Limits

QA used one player in a local integrated test world. A second-player/multiplayer session, shader packs, and dedicated server interaction were not tested. The standard MCPFabric trace did not expose body yaw independently from head/look yaw. Attacks, breaking blocks, held-item/equipment animation, and the untested swimming/fall-flying transitions remain outside this live QA pass.
