# Echo Anchor showcase

Use the Echo Anchor once to record for up to 16 seconds, then use it again to rewind. The local world turns black-and-white during the two-second return; only when the real player reaches the recorded start does color return and the six-second full-body cyan/amethyst replay begin. A short trail of pale wisps follows the actual returning player. `rewindGrayscale=false` disables the visual effect for the local client.

The previous direct Anchor recipe is replaced by an Echo Shard survival chain: two Resonant Alloy Ingots from amethyst, copper, redstone and iron; an Echo Core from one ingot, amethyst, gold, an Ancient City Echo Shard and an Ender Pearl; then the Anchor from the core, the second ingot, amethyst, copper and a Clock. The established item ID and cooldown saves are unchanged.

Actual Minecraft captures and MCPFabric results are listed in the [Stage 02.2 test report](TEST_REPORT_STAGE_02_2.md). See the [design notes](STAGE_02_2_DESIGN.md) for the completion timeline and [MCPFabric setup and QA](MCPFABRIC_SETUP_AND_QA.md) for the isolated testing setup.
# Stage 02.3 — accurate route ghost and recipe viewer

The beta.4 route ghost independently follows recorded torso and head direction and advances the captured walk cycle only as the original player moved. It retains sideways/backward facing, crouch, swimming and fall-flying poses. JEI is a test-client-only tool used to inspect the three crafting stages; it is not a runtime dependency. See [the Stage 02.3 test report](TEST_REPORT_STAGE_02_3.md) for live observations and screenshot evidence.
