package com.mentality.echo_anchor.net;

import com.mentality.echo_anchor.EchoAnchorMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Small server-authoritative HUD snapshot. Sent only to the player who owns the anchor. */
public record HudStatePayload(int phase, int progress, int ticksRemaining, int cooldownSeconds, boolean rescue)
        implements CustomPacketPayload {
    public static final Type<HudStatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EchoAnchorMod.MOD_ID, "hud_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HudStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HudStatePayload::phase,
            ByteBufCodecs.VAR_INT, HudStatePayload::progress,
            ByteBufCodecs.VAR_INT, HudStatePayload::ticksRemaining,
            ByteBufCodecs.VAR_INT, HudStatePayload::cooldownSeconds,
            ByteBufCodecs.BOOL, HudStatePayload::rescue,
            HudStatePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
