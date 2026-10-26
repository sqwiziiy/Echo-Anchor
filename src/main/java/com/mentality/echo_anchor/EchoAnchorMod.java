package com.mentality.echo_anchor;

import com.mentality.echo_anchor.core.Trail;
import com.mentality.echo_anchor.core.TrailPoint;
import com.mentality.echo_anchor.core.RewindCompletion;
import com.mentality.echo_anchor.net.HudStatePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class EchoAnchorMod implements ModInitializer {
    public static final String MOD_ID = "echo_anchor";
    public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "echo_anchor"));
    public static final Item ECHO_ANCHOR = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, new Item(new Item.Properties().stacksTo(1).setId(ITEM_KEY)));
    private static final ResourceKey<Item> PROJECTION_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "echo_projection"));
    public static final ResourceKey<Item> RESONANT_INGOT_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "resonant_alloy_ingot"));
    public static final ResourceKey<Item> ECHO_CORE_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "echo_core"));
    private static final ResourceKey<EntityType<?>> ECHO_ENTITY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "echo_projection"));
    public static final EntityType<EchoProjectionEntity> ECHO_ENTITY = net.minecraft.core.Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ECHO_ENTITY_KEY, EntityType.Builder.of(EchoProjectionEntity::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .clientTrackingRange(8).updateInterval(1).noSave().noSummon().noLootTable().build(ECHO_ENTITY_KEY));
    public static final Item ECHO_PROJECTION = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, PROJECTION_KEY, new Item(new Item.Properties().stacksTo(1).setId(PROJECTION_KEY)));
    public static final Item RESONANT_ALLOY_INGOT = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, RESONANT_INGOT_KEY,
            new CraftingComponentItem(new Item.Properties().setId(RESONANT_INGOT_KEY), "tooltip.echo_anchor.resonant_alloy_ingot"));
    public static final Item ECHO_CORE = net.minecraft.core.Registry.register(BuiltInRegistries.ITEM, ECHO_CORE_KEY,
            new CraftingComponentItem(new Item.Properties().setId(ECHO_CORE_KEY), "tooltip.echo_anchor.echo_core"));
    public static final SimpleParticleType ANCHOR_RUNE = particle("anchor_rune");
    public static final SimpleParticleType ECHO_TRAIL = particle("echo_trail");
    public static final SimpleParticleType ECHO_SPARK = particle("echo_spark");
    public static final SimpleParticleType TIME_FRACTURE = particle("time_fracture");
    public static final SimpleParticleType REWIND_WISP = particle("rewind_wisp");
    private static final SoundEvent ANCHOR_PLACE = sound("anchor_place");
    private static final SoundEvent RECORD_TICK = sound("record_tick");
    private static final SoundEvent REWIND_START = sound("rewind_start");
    private static final SoundEvent REWIND_LOOP = sound("rewind_loop");
    private static final SoundEvent REWIND_FINISH = sound("rewind_finish");
    private static final SoundEvent RESCUE = sound("rescue");
    private static final SoundEvent ECHO_DISSOLVE = sound("echo_dissolve");
    private static final long RECORD_TICKS = 16 * 20L;
    private static final long COOLDOWN_MILLIS = 45_000L;
    private static final int REWIND_TICKS = 40;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Integer> RESCUE_GRACE = new HashMap<>();
    private static final Map<UUID, DecoyPlayback> DECOYS = new HashMap<>();
    private static Path cooldownFile;

    @Override public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(HudStatePayload.TYPE, HudStatePayload.CODEC);
        // Keep the legacy projection item registered so old stacks remain valid; it is an internal effect token.
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
            output.accept(ECHO_ANCHOR);
            output.accept(RESONANT_ALLOY_INGOT);
            output.accept(ECHO_CORE);
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player.getItemInHand(hand).getItem() != ECHO_ANCHOR || world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
            if (hand != InteractionHand.MAIN_HAND || serverPlayer.isSpectator()) return InteractionResult.PASS;
            useAnchor(serverPlayer);
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(EchoAnchorMod::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            SESSIONS.remove(id);
            RESCUE_GRACE.remove(id);
            removeDecoy(id);
        });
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
            if (session == null || session.phase == SessionPhase.REWINDING || session.trail.size() < 30 || !safeRoute(player, session)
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
        if (existing != null && existing.phase == SessionPhase.RECORDING) {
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
        syncHud(player, 1, 0, (int) RECORD_TICKS, 0, false);
        levelOf(player).playSound(null, player.blockPosition(), ANCHOR_PLACE, SoundSource.PLAYERS, 0.75F, 1.3F);
        ring(levelOf(player), player.getX(), player.getY() + 0.1, player.getZ(), 0.2, 18, ANCHOR_RUNE);
    }

    private static boolean startRewind(ServerPlayer player, Session session, boolean rescue) {
        if (session.trail.size() < 30) return false;
        session.phase = SessionPhase.REWINDING;
        session.rescue = rescue;
        session.rewindTick = 0;
        session.rewindDuration = Math.max(30, Math.min(50, REWIND_TICKS));
        player.sendSystemMessage(Component.translatable("echo_anchor.status.rewinding"));
        ServerLevel level = levelOf(player);
        syncHud(player, rescue ? 4 : 2, 0, session.rewindDuration, 0, rescue);
        if (!rescue) level.playSound(null, player.blockPosition(), REWIND_START, SoundSource.PLAYERS, 0.85F, 1.0F);
        else level.playSound(null, player.blockPosition(), RESCUE, SoundSource.PLAYERS, 0.8F, 0.75F);
        return true;
    }

    private static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Session session = SESSIONS.get(player.getUUID());
            if (session == null) {
                long until = COOLDOWNS.getOrDefault(player.getUUID(), 0L);
                if (until > now) {
                    if (player.tickCount % 20 == 0) syncHud(player, 3, 0, 0, (int) Math.ceil((until - now) / 1000.0), false);
                }
                continue;
            }
            if (!player.isAlive() || player.isPassenger() || levelOf(player) != session.level
                    || !session.level.getWorldBorder().isWithinBounds(player.blockPosition())) {
                SESSIONS.remove(player.getUUID());
                syncHud(player, 0, 0, 0, 0, false);
                player.sendSystemMessage(Component.translatable("echo_anchor.status.cancelled"));
                continue;
            }
            if (session.phase == SessionPhase.REWINDING) {
                tickRewind(player, session);
            } else {
                long elapsed = session.level.getGameTime() - session.startedTick;
                if (elapsed >= RECORD_TICKS) {
                    SESSIONS.remove(player.getUUID());
                    syncHud(player, 0, 0, 0, 0, false);
                    player.sendSystemMessage(Component.translatable("echo_anchor.status.expired"));
                    session.level.playSound(null, player.blockPosition(), ECHO_DISSOLVE, SoundSource.PLAYERS, 0.55F, 1.2F);
                    ring(session.level, player.getX(), player.getY() + 0.4, player.getZ(), 0.65, 8, TIME_FRACTURE);
                    continue;
                }
                session.trail.add(point(player, session.level.getGameTime()));
                if (elapsed % 5 == 0) {
                    animateAnchor(session, elapsed);
                    if (session.trail.size() > 12) {
                        TrailPoint sample = session.trail.get(Math.max(0, session.trail.size() - 8));
                        session.level.sendParticles(ECHO_TRAIL, sample.x(), sample.y() + 0.08, sample.z(), 1, 0, 0, 0, 0);
                    }
                }
                if (elapsed % 5 == 0) syncHud(player, 1, (int) Math.min(100, elapsed * 100 / RECORD_TICKS), (int) (RECORD_TICKS - elapsed), 0, false);
                if (elapsed % 40 == 0) session.level.playSound(null, player.blockPosition(), RECORD_TICK, SoundSource.PLAYERS, 0.18F, 0.9F + (elapsed % 80) / 400.0F);
            }
        }
        tickDecoys(server);
    }

    private static void animateAnchor(Session session, long elapsed) {
        TrailPoint anchor = session.trail.get(0);
        double grow = Math.min(1.0, elapsed / 6.0);
        double radius = 0.8 * grow;
        double rotation = elapsed * 0.045;
        for (int i = 0; i < 6; i++) {
            double angle = rotation + Math.PI * 2 * i / 6;
            session.level.sendParticles(ANCHOR_RUNE, anchor.x() + Math.cos(angle) * radius,
                    anchor.y() + 0.12 + Math.sin(elapsed * 0.09 + i) * 0.08, anchor.z() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
        if (elapsed % 20 == 0) session.level.sendParticles(ECHO_SPARK, anchor.x(), anchor.y() + 0.35, anchor.z(), 1, 0.04, 0.04, 0.04, 0);
    }

    private static void tickRewind(ServerPlayer player, Session session) {
        int next = session.rewindTick + 1;
        double sampleAge = (session.trail.size() - 1.0) * next / session.rewindDuration;
        TrailPoint destination = session.trail.fromNewest(sampleAge);
        if (!safeSegment(player, session.level, destination)) {
            finish(player, session, false, true);
            return;
        }
        double oldX = player.getX(), oldY = player.getY(), oldZ = player.getZ();
        player.teleportTo(session.level, destination.x(), destination.y(), destination.z(), Set.of(), destination.headYaw(), destination.pitch(), false);
        player.setYBodyRot(destination.bodyYaw());
        player.setYHeadRot(destination.headYaw());
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        session.rewindTick = next;
        if (next == 1 || next == session.rewindDuration) {
            session.level.sendParticles(ECHO_SPARK, destination.x(), destination.y() + 0.85, destination.z(), 5, 0.12, 0.22, 0.12, 0.01);
        }
        if (next % 5 == 0) session.level.sendParticles(TIME_FRACTURE, destination.x(), destination.y() + 0.4, destination.z(), 1, 0, 0.02, 0, 0);
        if (next % 4 == 0) {
            // Follow the real reverse path with four brief wisps; never emit a second humanoid during rewind.
            for (int i = 1; i <= 4; i++) {
                TrailPoint wisp = session.trail.fromNewest(Math.min(session.trail.size() - 1.0, sampleAge + i * 2.0));
                session.level.sendParticles(REWIND_WISP, wisp.x(), wisp.y() + 0.9, wisp.z(), 1, 0, 0, 0, 0);
            }
        }
        if (next % 5 == 0) syncHud(player, session.rescue ? 4 : 2, (int) (next * 100.0 / session.rewindDuration), session.rewindDuration - next, 0, session.rescue);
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
        if (success) {
            TrailPoint origin = session.trail.get(0);
            double dx = player.getX() - origin.x(), dy = player.getY() - origin.y(), dz = player.getZ() - origin.z();
            success = levelOf(player) == session.level && RewindCompletion.reachedOrigin(true, dx, dy, dz);
            if (!success) unsafe = true;
        }
        if (success) session.phase = SessionPhase.REWIND_COMPLETE;
        SESSIONS.remove(player.getUUID());
        RESCUE_GRACE.remove(player.getUUID());
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        long cooldownSeconds = 0;
        if (success || session.rescue) {
            long until = System.currentTimeMillis() + COOLDOWN_MILLIS;
            COOLDOWNS.put(player.getUUID(), until);
            cooldownSeconds = (int) Math.ceil(COOLDOWN_MILLIS / 1000.0);
            saveCooldowns(player.level().getServer());
        }
        syncHud(player, cooldownSeconds > 0 ? 3 : 0, success ? 100 : 0, 0, (int) cooldownSeconds, false);
        if (success) {
            var firstRewind = player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(MOD_ID, "first_rewind"));
            if (firstRewind != null) player.getAdvancements().award(firstRewind, "rewind");
            player.sendSystemMessage(Component.translatable("echo_anchor.status.finished"));
            session.level.playSound(null, player.blockPosition(), REWIND_FINISH, SoundSource.PLAYERS, 0.9F, 1.0F);
            ring(session.level, player.getX(), player.getY() + 0.3, player.getZ(), 1.2, 24, ECHO_SPARK);
            spawnDecoy(player, session);
        } else {
            player.sendSystemMessage(Component.translatable(unsafe ? "echo_anchor.status.unsafe" : "echo_anchor.status.cancelled"));
        }
        if (session.rescue && player.isAlive()) player.setHealth(Math.max(1.0F, Math.min(2.0F, player.getHealth())));
    }

    private static void syncHud(ServerPlayer player, int phase, int progress, int ticks, int cooldown, boolean rescue) {
        if (ServerPlayNetworking.canSend(player, HudStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, new HudStatePayload(phase, Math.max(0, Math.min(100, progress)),
                    Math.max(0, ticks), Math.max(0, cooldown), rescue));
        }
    }

    private static void spawnDecoy(ServerPlayer owner, Session session) {
        removeDecoy(owner.getUUID());
        List<TrailPoint> path = session.trail.snapshot();
        if (path.size() < 2) return;
        EchoProjectionEntity ghost = new EchoProjectionEntity(ECHO_ENTITY, session.level);
        ghost.setDecoy(true);
        ghost.setSkinOwner(owner.getUUID());
        ghost.setNoGravity(true);
        TrailPoint first = path.get(0);
        ghost.setPos(first.x(), first.y() + 0.25, first.z());
        ghost.setReplayPose(first);
        if (session.level.addFreshEntity(ghost)) DECOYS.put(owner.getUUID(), new DecoyPlayback(session.level, ghost, path));
    }

    private static void tickDecoys(MinecraftServer server) {
        var iterator = DECOYS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            DecoyPlayback playback = entry.getValue();
            if (owner == null || !owner.isAlive() || owner.level() != playback.level || playback.age >= 120) {
                playback.entity.discard();
                iterator.remove();
                continue;
            }
            playback.age++;
            double index = (playback.path.size() - 1.0) * playback.age / 120.0;
            int lo = (int) Math.floor(index), hi = Math.min(playback.path.size() - 1, lo + 1);
            TrailPoint point = TrailPoint.lerp(playback.path.get(lo), playback.path.get(hi), index - lo);
            if (!playback.level.hasChunkAt(BlockPos.containing(point.x(), point.y(), point.z()))) {
                playback.entity.discard();
                iterator.remove();
                continue;
            }
            playback.entity.setPos(point.x(), point.y(), point.z());
            playback.entity.setReplayPose(point);
            if (playback.age % 12 == 0) playback.level.sendParticles(ECHO_SPARK, point.x(), point.y() + 0.6, point.z(), 1, 0.04, 0.1, 0.04, 0);
        }
    }

    private static void removeDecoy(UUID owner) {
        DecoyPlayback playback = DECOYS.remove(owner);
        if (playback != null) playback.entity.discard();
    }

    private static SimpleParticleType particle(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        return net.minecraft.core.Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, FabricParticleTypes.simple());
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        return net.minecraft.core.Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static ServerLevel levelOf(ServerPlayer player) { return (ServerLevel) player.level(); }

    private static TrailPoint point(ServerPlayer player, long tick) {
        int flags = 0;
        if (player.onGround()) flags |= TrailPoint.ON_GROUND;
        if (player.isCrouching()) flags |= TrailPoint.CROUCHING;
        if (player.isSprinting()) flags |= TrailPoint.SPRINTING;
        if (player.isSwimming()) flags |= TrailPoint.SWIMMING;
        if (player.isFallFlying()) flags |= TrailPoint.FALL_FLYING;
        return new TrailPoint(player.getX(), player.getY(), player.getZ(), player.yBodyRot, player.yHeadRot,
                player.getXRot(), player.walkAnimation.position(), player.walkAnimation.speed(), flags, tick);
    }
    private static void ring(ServerLevel level, double x, double y, double z, double radius, int count, SimpleParticleType type) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            level.sendParticles(type, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 1, 0, 0.015, 0, 0);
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
        SessionPhase phase = SessionPhase.RECORDING;
        boolean rescue;
        int rewindTick;
        int rewindDuration;
        Session(ServerLevel level, String dimension, long startedTick) { this.level = level; this.dimension = dimension; this.startedTick = startedTick; }
    }

    private enum SessionPhase { RECORDING, REWINDING, REWIND_COMPLETE }

    private static final class DecoyPlayback {
        final ServerLevel level;
        final EchoProjectionEntity entity;
        final List<TrailPoint> path;
        int age;
        DecoyPlayback(ServerLevel level, EchoProjectionEntity entity, List<TrailPoint> path) {
            this.level = level; this.entity = entity; this.path = path;
        }
    }
}
