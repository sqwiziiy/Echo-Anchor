# Echo Anchor 2.0.0-beta.5

Minecraft 26.3 · Fabric · Java 25+

This beta addresses a player-model animation bug in the replay ghost. Minecraft 26.3 divides idle limb animation inputs by a model speed value; the renderer had supplied the walk animation speed instead, producing invalid arm and leg rotations at rest. The renderer now uses the vanilla divisor and clamps non-finite recorded animation values.

The release pipeline is triggered only when a GitHub Release is published. It rebuilds and checks the tag, adds the exact JAR and SHA-256 to that GitHub Release, and creates an unlisted Modrinth version only after a permitted project ID and `VERSION_CREATE` token have been configured.

This is a beta, not a stable release. See [the Stage 03 QA report](TEST_REPORT_STAGE_03.md) for test evidence and unverified cases.
