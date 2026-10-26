# Stage 02.1 design notes

## Observed Stage 02 structure

- `EchoAnchorMod` owns the `echo_anchor` item, the legacy `echo_projection` item ID, sounds, particles, server-side recording, 40-tick rewind, collision checks, cooldown persistence, and the 120-tick playback map.
- `Trail` stores up to 320 five-per-second samples. `TrailPoint.lerp` interpolates the replay route; trail data remains on the server and is not broadcast as a full path.
- Before this stage, the playback map spawned one `Display.ItemDisplay` holding `echo_projection`. That second item had no use callback and no recipe; it was only an inert icon used as the decoy visual.
- The split client source set contains the HUD, particle providers, key controls and loop sound. It did not previously register an entity renderer.

## Chosen implementation

- The old item ID stays registered for save compatibility, and its icon/model stay available for old stacks, but it is no longer inserted into a normal creative tab. Rewind now creates the decoy as an effect; players only need the Echo Anchor item.
- A small `echo_projection` entity is registered with no save, no summon command, no loot table, no hitbox, no pushing, and no damage response. Server code sets its position and yaw from the recorded path, tracks no more than one playback per owner, and discards it on timeout, owner logout/death/dimension change, unloaded route, or replacement.
- During rewind, one translucent afterimage follows the server-validated route with a short sample lag, then is removed. Successful rewind starts a single 120-tick replay of the original route. This keeps the effect bounded below the six-afterimage ceiling.
- Client rendering uses Minecraft 26.3 `PlayerModel` geometry, both `PLAYER` and `PLAYER_SLIM` layers, and original 64x64 cyan/amethyst spectral UV textures. The normal translucent entity render type draws the body itself; no downloaded skin, GL state changes, or render mixin is used. UUID-deterministic vanilla profile defaults choose wide/slim proportions. Head/body yaw and walk animation derive from synchronized entity pose/position. A first-person camera suppresses an echo that overlaps the camera.
- The gameplay remains server authoritative. The entity synchronizes only its phase and a UUID used to choose a built-in default skin; the path and all safety checks remain on the server.

## Acceptance criteria

1. Standard creative inventory contains one purposeful Echo Anchor item. Existing `echo_projection` stacks retain a registered model and name.
2. Rewind has a full player-shaped reverse afterimage; completion creates one full-body decoy that replays the old route and fades away after about six seconds.
3. No AI, targeting, inventory, collision, drops, or persistent ghost entity is introduced.
4. Fabric/JUnit tests, asset validation, staged-JAR inspection, dedicated server and dev client startup are recorded in `docs/TEST_REPORT_STAGE_02_1.md`.
5. MCPFabric installation and any actual in-game checks are recorded separately in `docs/MCPFABRIC_SETUP_AND_QA.md`, with visual claims limited to captured game evidence.

## Known scope limit

The player's own skin is not fetched; the original spectral texture is UV-mapped to the vanilla model. This avoids skin-network dependency and copied third-party assets. The appearance is visually checked using actual MCPFabric captures listed in the test report.
