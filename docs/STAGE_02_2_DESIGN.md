# Stage 02.2 — ChronoVision and survival crafting

## Timeline and authority

1. **Record:** the owner session stores the dimension and a bounded route. No Echo Projection entity is created.
2. **Rewind:** the server moves the real player through the recorded route in reverse over 40 ticks, validating every step as before. Four brief wisps trail recent route points every four ticks; they are particles, not a second player model. The owner receives the rewind phase and the local client applies its grayscale post effect.
3. **Completion:** the server requires a successful return in the original level and a distance of at most 0.25 blocks from the first recorded point. An interrupted or unsafe route cancels without a decoy. The owner HUD phase ends, which removes only Echo Anchor's post-effect ID.
4. **Playback:** after validated arrival, one translucent cyan/amethyst Echo Decoy spawns at the route origin and plays the samples forward over 120 ticks. Existing six-second lifetime, cleanup and cooldown behavior remain.

The local client setting `rewindGrayscale` defaults to `true`, is persisted in `config/echo_anchor/client.properties`, and can disable this visual without affecting movement. It checks whether the 26.3 renderer applied the post effect, removes only its own identifier on cleanup/failure, and logs a single warning when unsupported. No Iris/Sodium compatibility claim is made.

## Recipe progression

```text
2 × Resonant Alloy Ingot
  2 Amethyst Shards + 1 Copper Ingot + 2 Redstone + 1 Iron Ingot
                  │ 1 ingot + 2 Amethyst + 2 Gold Nuggets
                  │ + 1 Echo Shard + 1 Ender Pearl
                  ▼
             1 Echo Core
                  │ + 1 Resonant Alloy Ingot + 2 Amethyst Shards
                  │ + 2 Copper Ingots + 1 Clock
                  ▼
             1 Echo Anchor
```

Every step is a vanilla shaped 3×3 crafting-table recipe. Recipe-book entries unlock from vanilla inventory events: holding an Iron Ingot reveals the alloy, an Echo Shard reveals the core, and the Echo Core reveals the final Anchor. The old direct Anchor recipe is intentionally replaced. Echo Shard and Amethyst remain mandatory; the two intermediate items are registered stackable items with original pixel art and bilingual names/tooltips.

## Scope retained

Minecraft 26.3 + Fabric remains the only target. Item ID `echo_anchor:echo_anchor`, saved cooldowns, server authority, the 16-second route buffer, 40-tick rewind, rescue checks, 120-tick decoy and existing sound/HUD controls are retained. No backports, new dependencies, ores or world generation are added.
