# Stage 02.2 — beta.3 test report

## Build and validation

- `./gradlew clean test build stageJar` — success; JUnit **9/9** (5 existing Trail tests and 4 origin-completion tests), zero failures/errors/skips.
- `python3 tools/assets/validate_assets.py` — success: 18 RGBA PNGs, 7 mono Vorbis cues, JSON/resources and advancement links validated; peaks −2.6…−1.4 dBFS.
- `./gradlew runServer` — Minecraft 26.3/Fabric 0.19.5/Java 25 started and reached `Done`; it loaded 1,870 advancements.
- `unzip -t dist/EchoAnchor-2.0.0-beta.3+mc26.3-fabric.jar` — no archive errors.
- The staged archive is 154,335 bytes; SHA-256 `abcffc08e2f487dcca18aa38c7ea9d97d5783e325e495f09eec2ec6cd976ab5f`.

## MCPFabric gameplay evidence

The test ran in the disposable `run/mcpfabric-test` game directory with MCPFabric `0.8.0+26.3`; materials and recipe unlocks were supplied only to the test player. The actual progression was then crafted through MCPFabric's in-game crafting flow on a crafting table.

- Crafted two `echo_anchor:resonant_alloy_ingot`; inventory counts changed from 6 to 4 Amethyst Shards, 3 to 2 Copper Ingots, and consumed both Redstone plus the Iron Ingot.
- Crafted one `echo_anchor:echo_core`; it consumed one Echo Shard, two Gold Nuggets, one Ender Pearl, two Amethyst Shards and one alloy. `echo_anchor:echo_anchor` was then crafted; it consumed the remaining recipe ingredients. MCPFabric confirmed two Anchors total (the original test item plus the crafted one).
- In a fresh beta.3 player session, I took the three recipe unlocks, then gave the test player an Iron Ingot, Echo Shard and Echo Core in sequence. `get_recipes` reported the alloy, core and Anchor recipes as unlocked after each corresponding ingredient event. This confirms recipe-book progression uses the 26.3 advancement format.
- Recorded a 14.6-block player displacement over a turn, rewound to the exact starting coordinates `(20.5, 101, 18.5)`, observed zero `echo_anchor:echo_projection` entities during the rewind, then observed one after successful completion. An arrival query placed the decoy 5.32 blocks along the forward route; subsequent query found it gone after its six-second lifetime.
- A second live capture shows the full-body tinted Echo Decoy; entity queries found one during forward playback and none after expiry.
- A stone block placed on the return path stopped another rewind. The local effect cleared, the scene returned to color, the action bar reported the blocked route, and entity queries found no decoy.
- On a restarted beta.3 client with `rewindGrayscale=false` and `particleDensity=1`, a real mid-rewind capture remained colored while no premature entity was present. This verifies the local opt-out and lower-density setting.
- The real mid-rewind screenshot visibly shows a monochrome world and readable rewind HUD. A real color screenshot of the same test area was captured before activating the anchor.

Screenshots are unmodified MCPFabric captures:

- `test-artifacts/mcpfabric/beta3-baseline-color.png` — colored test world before rewind.
- `test-artifacts/mcpfabric/beta3-mid-rewind-grayscale.png` — actual 26.3 client during reverse movement; grayscale is active, HUD remains readable, and the entity query returned zero decoys.
- `test-artifacts/mcpfabric/beta3-arrival-decoy.png` — color restored at arrival; server entity query shows the newly created decoy at the recorded route.
- `test-artifacts/mcpfabric/beta3-decoy-visible.png` — actual full-body, cyan/amethyst-tinted model during forward playback; the server query returned one projection 6.28 blocks from the player.
- `test-artifacts/mcpfabric/beta3-cancel-mid-grayscale.png` — actual monochrome view and wisps during the interrupted rewind; the query returned zero projections.
- `test-artifacts/mcpfabric/beta3-cancel-cleanup.png` — after an obstruction stopped the return, the view is colored again and the action bar reports the blocked path; a second query returned zero projections.
- `test-artifacts/mcpfabric/beta3-grayscale-off-midrewind.png` — actual colored world during reverse movement with grayscale disabled and low particle density.
- `test-artifacts/mcpfabric/beta3-crafted-inventory.png` — live inventory scene after the crafted Anchor was produced.

## Not tested

- Shader-pack compatibility (including Iris/Sodium), forced renderer-fallback handling, and isolation from a second authenticated player were not tested. No compatibility claim is made.
- The client emitted a non-fatal 401 while fetching Mojang user properties/Realms metadata in the disposable offline test session; it did not affect local gameplay or the Minecraft server test.
