package com.mentality.echo_anchor;

import com.mentality.echo_anchor.core.Trail;
import com.mentality.echo_anchor.core.TrailPoint;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class EchoAnchorMod implements ModInitializer {
    public static final String MOD_ID = "echo_anchor";
    public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "echo_anchor"));
    public static final Item ECHO_ANCHOR = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, new Item(new Item.Properties().stacksTo(1).setId(ITEM_KEY)));
    private static final SoundEvent ANCHOR_PLACE = sound("anchor_place");
    private static final SoundEvent REWIND_START = sound("rewind_start");
    private static final SoundEvent REWIND_TICK = sound("rewind_tick");
    private static final SoundEvent REWIND_FINISH = sound("rewind_finish");
    private static final SoundEvent RESCUE = sound("rescue");
    private static final SoundEvent ECHO_DISSOLVE = sound("echo_dissolve");
    private static final long RECORD_TICKS = 16 * 20L;
    private static final long COOLDOWN_MILLIS = 45_000L;
    private static final int REWIND_TICKS = 40;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Integer> RESCUE_GRACE = new HashMap<>();
    private static Path cooldownFile;

    @Override public void onInitialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(ECHO_ANCHOR));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player.getItemInHand(hand).getItem() != ECHO_ANCHOR || world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
            if (hand != InteractionHand.MAIN_HAND || serverPlayer.isSpectator()) return InteractionResult.PASS;
            useAnchor(serverPlayer);
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(EchoAnchorMod::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { SESSIONS.remove(handler.player.getUUID()); RESCUE_GRACE.remove(handler.player.getUUID()); });
        ServerLifecycleEvents.SERVER_STARTED.register(EchoAnchorMod::loadCooldowns);
        ServerLifecycleEvents.SERVER_STOPPING.register(EchoAnchorMod::saveCooldowns);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (!(entity instanceof ServerPlayer player)) return true;
            boolean bypass = damageSource.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                    || damageSource.is(DamageTypes.GENERIC_KILL) || damageSource.is(DamageTypes.FELL_OUT_OF_WORLD);
            if (bypass) return true;
            Integer protectedUntil = RESCUE_GRACE.get(player.getUUID());
            if (protectedUntil != null && player.tickCount < protectedUntil) {
                player.setHealth(1.0F);
                return false;
            }
            Session session = SESSIONS.get(player.getUUID());
            if (session == null || session.rewinding || session.trail.size() < 30 || !safeRoute(player, session)
                    || !startRewind(player, session, true)) return true;
            player.setHealth(1.0F);
            player.setInvulnerableTime(40);
            RESCUE_GRACE.put(player.getUUID(), player.tickCount + 40);
            return false;
        });
    }

    private static void useAnchor(ServerPlayer player) {
        UUID id = player.getUUID();
        Session existing = SESSIONS.get(id);
        long until = COOLDOWNS.getOrDefault(id, 0L);
        long now = System.currentTimeMillis();
        if (existing != null && !existing.rewinding) {
            if (existing.level != levelOf(player) || existing.trail.size() < 30) {
                player.sendSystemMessage(Component.translatable("echo_anchor.status.unsafe"));
                return;
            }
            startRewind(player, existing, false);
            return;
        }
        if (existing != null) return;
        if (until > now) {
            player.sendSystemMessage(Component.translatable("echo_anchor.status.cooldown", (until - now + 999) / 1000));
            return;
        }
        Session session = new Session(levelOf(player), levelOf(player).dimension().identifier().toString(), levelOf(player).getGameTime());
        session.trail.add(point(player, session.startedTick));
        SESSIONS.put(id, session);
        player.sendSystemMessage(Component.translatable("echo_anchor.status.started"));
        levelOf(player).playSound(null, player.blockPosition(), ANCHOR_PLACE, SoundSource.PLAYERS, 0.75F, 1.3F);
        ring(levelOf(player), player.getX(), player.getY() + 0.1, player.getZ(), 1.0, 18);
    }

    private static boolean startRewind(ServerPlayer player, Session session, boolean rescue) {
        if (session.trail.size() < 30) return false;
        session.rewinding = true;
        session.rescue = rescue;
        session.rewindTick = 0;
        session.rewindDuration = Math.max(30, Math.min(50, REWIND_TICKS));
        player.sendSystemMessage(Component.translatable("echo_anchor.status.rewinding"));
        ServerLevel level = levelOf(player);
        if (!rescue) level.playSound(null, player.blockPosition(), REWIND_START, SoundSource.PLAYERS, 0.85F, 1.0F);
        else level.playSound(null, player.blockPosition(), RESCUE, SoundSource.PLAYERS, 0.8F, 0.75F);
        return true;
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Session session = SESSIONS.get(player.getUUID());
            if (session == null) continue;
            if (!player.isAlive() || player.isPassenger() || levelOf(player) != session.level
                    || !session.level.getWorldBorder().isWithinBounds(player.blockPosition())) {
                SESSIONS.remove(player.getUUID());
                player.sendSystemMessage(Component.translatable("echo_anchor.status.cancelled"));
                continue;
            }
            if (session.rewinding) {
                tickRewind(player, session);
            } else {
                long elapsed = session.level.getGameTime() - session.startedTick;
                if (elapsed >= RECORD_TICKS) {
                    SESSIONS.remove(player.getUUID());
                    player.sendSystemMessage(Component.translatable("echo_anchor.status.expired"));
                    session.level.playSound(null, player.blockPosition(), ECHO_DISSOLVE, SoundSource.PLAYERS, 0.55F, 1.2F);
                    ring(session.level, player.getX(), player.getY() + 0.4, player.getZ(), 0.65, 8);
                    continue;
                }
                session.trail.add(point(player, session.level.getGameTime()));
                if (elapsed % 10 == 0) session.level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.15, player.getZ(), 1, 0.08, 0.12, 0.08, 0.005);
            }
        }
    }

    private static void tickRewind(ServerPlayer player, Session session) {
        int next = session.rewindTick + 1;
        double sampleAge = (session.trail.size() - 1.0) * next / session.rewindDuration;
        TrailPoint destination = session.trail.fromNewest(sampleAge);
        if (!safeSegment(player, session.level, destination)) {
            finish(player, session, false, true);
            return;
        }
        player.teleportTo(session.level, destination.x(), destination.y(), destination.z(), Set.of(), destination.yaw(), destination.pitch(), false);
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        session.rewindTick = next;
        session.level.sendParticles(ParticleTypes.PORTAL, destination.x(), destination.y() + 0.8, destination.z(), 5, 0.18, 0.35, 0.18, 0.06);
        session.level.sendParticles(ParticleTypes.END_ROD, destination.x(), destination.y() + 0.9, destination.z(), 1, 0.05, 0.1, 0.05, 0.01);
        if (next % 10 == 0) session.level.playSound(null, player.blockPosition(), REWIND_TICK, SoundSource.PLAYERS, 0.22F, 0.9F + (next % 20) * 0.01F);
        if (next >= session.rewindDuration) finish(player, session, true, false);
    }

    private static boolean safeSegment(ServerPlayer player, ServerLevel level, TrailPoint target) {
        return safeSegmentFrom(player, level, player.getX(), player.getY(), player.getZ(), target);
    }

    private static boolean safeSegmentFrom(ServerPlayer player, ServerLevel level, double fromX, double fromY, double fromZ, TrailPoint target) {
        double dx = target.x() - fromX, dy = target.y() - fromY, dz = target.z() - fromZ;
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) > 8.0) return false;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / 0.35));
        AABB box = player.getBoundingBox();
        for (int i = 1; i <= steps; i++) {
            double x = fromX + dx * i / steps, y = fromY + dy * i / steps, z = fromZ + dz * i / steps;
            BlockPos pos = BlockPos.containing(x, y, z);
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            AABB candidate = box.move(x - player.getX(), y - player.getY(), z - player.getZ());
            if (!level.noCollision(player, candidate)) return false;
            if (level.getFluidState(pos).is(FluidTags.LAVA) || level.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)) return false;
        }
        return true;
    }

    private static boolean safeRoute(ServerPlayer player, Session session) {
        double x = player.getX(), y = player.getY(), z = player.getZ();
        for (int i = session.trail.size() - 1; i >= 0; i--) {
            TrailPoint next = session.trail.get(i);
            if (!safeSegmentFrom(player, session.level, x, y, z, next)) return false;
            x = next.x(); y = next.y(); z = next.z();
        }
        return true;
    }

    private static void finish(ServerPlayer player, Session session, boolean success, boolean unsafe) {
        SESSIONS.remove(player.getUUID());
        RESCUE_GRACE.remove(player.getUUID());
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        if (success || session.rescue) {
            long until = System.currentTimeMillis() + COOLDOWN_MILLIS;
            COOLDOWNS.put(player.getUUID(), until);
            saveCooldowns(player.level().getServer());
        }
        if (success) {
            player.sendSystemMessage(Component.translatable("echo_anchor.status.finished"));
            session.level.playSound(null, player.blockPosition(), REWIND_FINISH, SoundSource.PLAYERS, 0.9F, 1.0F);
            ring(session.level, player.getX(), player.getY() + 0.3, player.getZ(), 1.2, 24);
        } else {
            player.sendSystemMessage(Component.translatable(unsafe ? "echo_anchor.status.unsafe" : "echo_anchor.status.cancelled"));
        }
        if (session.rescue && player.isAlive()) player.setHealth(Math.max(1.0F, Math.min(2.0F, player.getHealth())));
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        return net.minecraft.core.Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static ServerLevel levelOf(ServerPlayer player) { return (ServerLevel) player.level(); }

    private static TrailPoint point(ServerPlayer player, long tick) {
        return new TrailPoint(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(), tick);
    }
    private static void ring(ServerLevel level, double x, double y, double z, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            level.sendParticles(ParticleTypes.END_ROD, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 1, 0, 0.015, 0, 0);
        }
    }

    private static void loadCooldowns(MinecraftServer server) {
        cooldownFile = server.getWorldPath(LevelResource.ROOT).resolve("data/echo_anchor_cooldowns.properties");
        COOLDOWNS.clear();
        if (!Files.exists(cooldownFile)) return;
        try {
            for (String line : Files.readAllLines(cooldownFile, StandardCharsets.UTF_8)) {
                String[] entry = line.split("=", 2);
                if (entry.length == 2) COOLDOWNS.put(UUID.fromString(entry[0]), Long.parseLong(entry[1]));
            }
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("[echo_anchor] Could not read cooldown persistence: " + exception.getMessage());
        }
    }
    private static void saveCooldowns(MinecraftServer server) {
        if (cooldownFile == null) cooldownFile = server.getWorldPath(LevelResource.ROOT).resolve("data/echo_anchor_cooldowns.properties");
        try {
            Files.createDirectories(cooldownFile.getParent());
            StringBuilder data = new StringBuilder();
            long now = System.currentTimeMillis();
            COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);
            COOLDOWNS.forEach((id, timestamp) -> data.append(id).append('=').append(timestamp).append('\n'));
            Path temp = cooldownFile.resolveSibling(cooldownFile.getFileName() + ".tmp");
            Files.writeString(temp, data, StandardCharsets.UTF_8);
            try { Files.move(temp, cooldownFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (IOException ignored) { Files.move(temp, cooldownFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException exception) {
            System.err.println("[echo_anchor] Could not save cooldown persistence: " + exception.getMessage());
        }
    }

    private static final class Session {
        final ServerLevel level;
        final String dimension;
        final long startedTick;
        final Trail trail = new Trail();
        boolean rewinding;
        boolean rescue;
        int rewindTick;
        int rewindDuration;
        Session(ServerLevel level, String dimension, long startedTick) { this.level = level; this.dimension = dimension; this.startedTick = startedTick; }
    }
}
