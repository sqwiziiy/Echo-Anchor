# Architecture

- `com.mentality.echo_anchor.core.Trail` and `TrailPoint` are pure Java: a bounded 320-point ring buffer and fractional reverse sampling. They have no Minecraft imports and can be shared by later platform adapters.
- `com.mentality.echo_anchor.EchoAnchorMod` is the Fabric 26.3 server/common adapter. Item and sound registration use vanilla `Registry.register`; there are no bootstrap or registry-freeze mixins. Fabric callbacks handle item use, server ticks, disconnect cleanup, lifecycle persistence and lethal-damage rescue.
- Recording/session state is server-memory-only and tied to a `ServerLevel`; disconnect, death, riding, dimension change and border exit discard it. Cooldowns are persisted atomically in the save root as epoch milliseconds, so rejoin and restart do not reset them.
- Rewind sends server-authoritative movement corrections each tick, interpolates over 40 ticks, checks the swept path in <=0.35-block steps, refuses unloaded chunks and collision/hazard/border violations, zeros velocity, and resets fall distance. No inventory, health, XP, blocks or world state are rewound.
- The public mod namespace stays `echo_anchor`; Java package and Maven group are `com.mentality.echo_anchor` and `com.mentality` respectively. Resource JSON owns item identity/model, recipe and RU/EN strings.
- `tools/generate_assets.py` defines the included pixel art and synthesizes six mono Vorbis sounds; no third-party media sources are used for these files.

Build versions: Minecraft 26.3, Java release 25, Fabric Loader 0.19.5, Fabric API 0.165.0+26.3, Loom 1.19.3. Wrapper uses Gradle 9.8.2 because the available system JDK is 27; compiler output is fixed to Java 25.
