# Echo Anchor 2.0.0-beta.5

An early **Fabric 26.3** beta of a player movement-rewind mod.

## What's included

- Record up to **16 seconds** of movement and rewind through the path over about **2 seconds**.
- Local grayscale effect during rewind, with normal colors restored when rewind completes or aborts.
- A translucent player-shaped **Echo Decoy** that appears only after a successful return and replays the route for approximately six seconds.
- Recorded orientation and supported player poses, custom effects, HUD, and a **45-second cooldown**.
- Survival crafting using Resonant Alloy, an Echo Core, amethyst and an Ancient City Echo Shard.
- English and Russian translations. Both client and server require the mod and Fabric API.

## Requirements

- **Minecraft Java 26.3** · **Fabric Loader 0.19.5+** · **Fabric API 0.165.0+26.3** · **Java 25+**
- Install the attached `EchoAnchor-2.0.0-beta.5+mc26.3-fabric.jar` in `mods/` on both client and server. Install Fabric API separately.

## Known limitations

- Continuous position changes during ghost playback have **not** been fully verified in live gameplay.
- Two-player multiplayer effects and Sodium/Iris shader compatibility have **not** been tested.
- The ghost is cosmetic and does not attract mobs or replay attacks and block interactions.
- This is a **beta**. Back up your world before using it.

**Development disclosure:** Code implementation and procedural assets were developed with substantial assistance from OpenAI Codex under the direction, review and gameplay testing of sqwiziiy.

**License:** [GPL-3.0-only](https://github.com/sqwiziiy/Echo-Anchor/blob/main/LICENSE).
