# MCPFabric setup and gameplay QA

## Isolated installation

- MCPFabric mod: `0.8.0+26.3`, Fabric, Minecraft `26.3`; installed only in `run/mcpfabric-test/mods/` for the development client.
- Mod JAR SHA-512: `f65b0bd60bac90aabc7153fc2f165ec0951b3b82f544d6d45d619f5e4781f665145ad2ea106dea791d97014416945992cc6ec8f3f24c4d1806d20fcbcf4e3722`.
- MCPFabric source and Node build are outside the project under `/tmp/echo-anchor-devtools/mcpfabric`; Node `26.12.1`, npm `12.2.1`. Upstream build and its 65 tests passed. The upstream npm audit reported 4 advisories (2 moderate, 2 high); this development-only copy is not part of Echo Anchor.
- Codex CLI MCP entry `mcpfabric` is registered globally as a stdio server. Its private launcher reads the isolated client config at runtime; no credential is stored in the Codex entry or project. This already-open Codex session does not expose newly registered tools, so protocol checks used MCPFabric's official MCP server via its SDK client. A Codex restart/resume is needed for native tool discovery.
- Bridge binds only to `127.0.0.1:25599` and requires bearer authentication. The isolated config has vision and player control enabled, with world writes, commands, UI control, and supervised control disabled. Commands were enabled briefly only to provision the disposable test platform and item, then disabled before gameplay QA. The generated config/token is ignored and must not be committed.

## Observed integration run

MCPFabric reported client side, Minecraft `26.3`, integrated server active, and one test player. Called `get_status`, `list_worlds`, `join_world`, `get_screen`, `get_self`, `get_inventory`, `use_item`, `set_movement`, `stop_movement`, `look`, `screenshot`, and `query_entities`.

In the isolated `EchoAnchorQA` world, the held-item inventory query returned one `echo_anchor:echo_anchor`. Controlled movement changed the player's coordinates from `(0.5, 101, 0.5)` to `(-9.60, 101, 9.98)`; the second use returned the player to `(0.5, 101, 0.5)`, and the action bar reported rewind completion and the 45-second cooldown. Entity inspection found one `echo_anchor:echo_projection` during playback and none after its lifetime. A captured in-game rewind frame shows the complete head, torso, arms, and legs with the violet spectral material; this confirms the registered 26.3 renderer is actually used. Screenshots are real Minecraft captures, not generated mockups:

- `test-artifacts/mcpfabric/anchor-held.png` — anchor in hand.
- `test-artifacts/mcpfabric/recording-hud.png` — earlier active recording HUD capture.
- `test-artifacts/mcpfabric/stage021-rewind-ghost.png` — full-body violet model during rewind.
- `test-artifacts/mcpfabric/stage021-decoy-walk.png` — the full-body spectral decoy in a walking pose about four seconds into its six-second playback, viewed from the owner's first-person camera.

The renderer bug found during this run was that Minecraft 26.3 dispatches `AvatarRenderState` subclasses to its standard avatar renderer. Echo Anchor now returns a plain `EntityRenderState` and uses a separate internal `AvatarRenderState` for the vanilla `PlayerModel`. Live screenshots show the resulting tinted full-body rewind echo and the decoy walking along the saved route. Entity inspection confirmed one active projection and zero after its six-second lifetime. The decoy's cyan skin is selected by its synced phase; low-light screenshots make the tint appear darker than the rewind's violet. A second client was not available, so remote-player visibility is not verified.

A dedicated Fabric server with the full Fabric API `0.165.0+26.3` also reached `Done` on Java 25 and exited cleanly. It loaded Echo Anchor's common entrypoint without trying to initialize the client renderer.

## Coverage gaps

This was a single-player isolated dev client using vanilla rendering. The decoy was captured from the owner's first-person view; MCPFabric's exposed controls did not provide a perspective toggle, so a third-person owner view was not captured. No second client, multiplayer visibility, Sodium/Iris, shader pack, or production-install JAR client was available for this run. Dedicated server startup was checked separately; complete cross-player visual and mod-combination checks remain manual.

Official project references: [MCPFabric source](https://github.com/denfry/mcpfabric), [Minecraft 26.3 release](https://www.fabricmc.net/2026/09/15/263.html).
