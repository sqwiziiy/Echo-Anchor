package com.mentality.echo_anchor.client;

import com.mentality.echo_anchor.EchoAnchorMod;
import com.mentality.echo_anchor.net.HudStatePayload;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;

public final class EchoAnchorClient implements ClientModInitializer {
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(EchoAnchorMod.MOD_ID, "timeline");
    private static final Identifier GUI_TIMELINE = id("textures/gui/timeline.png");
    private static final Identifier GUI_RESCUE = id("textures/gui/rescue.png");
    private static final Identifier GUI_REWIND = id("textures/gui/rewind.png");
    private static final Identifier GUI_COOLDOWN = id("textures/gui/cooldown.png");
    private static final Identifier GUI_GENTLE = id("textures/gui/gentle.png");
    private static final Identifier REWIND_GRAYSCALE = id("rewind_grayscale");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean toggleWasDown, cycleWasDown;
    private static final int[] DENSITY = {0, 1, 2, 3};
    private static int density = 2;
    private static boolean hudEnabled = true;
    private static boolean gentle;
    private static boolean rewindGrayscale = true;
    private static boolean inRewindPhase;
    private static boolean rewindEffectRequested;
    private static boolean rewindEffectFailed;
    private static boolean rewindEffectWarningLogged;
    private static int rewindEffectCheckTicks;
    private static int phase, progress, ticks, cooldown;
    private static boolean rescue;
    private static long receivedAt;
    private static LoopSound loop;

    @Override public void onInitializeClient() {
        EntityRendererRegistry.register(EchoAnchorMod.ECHO_ENTITY, EchoProjectionRenderer::new);
        loadSettings();
        registerParticle(EchoAnchorMod.ANCHOR_RUNE, 0x79F5EF, 16, 0.05F);
        registerParticle(EchoAnchorMod.ECHO_TRAIL, 0x7BC9ED, 22, 0.0F);
        registerParticle(EchoAnchorMod.ECHO_SPARK, 0xD2FFFF, 12, 0.01F);
        registerParticle(EchoAnchorMod.TIME_FRACTURE, 0xA792FF, 18, 0.0F);
        registerParticle(EchoAnchorMod.REWIND_WISP, 0xE6E9EF, 10, 0.0F);
        ClientPlayNetworking.registerGlobalReceiver(HudStatePayload.TYPE, (payload, context) -> context.client().execute(() -> {
            phase = payload.phase(); progress = payload.progress(); ticks = payload.ticksRemaining();
            cooldown = payload.cooldownSeconds(); rescue = payload.rescue(); receivedAt = System.currentTimeMillis();
            setRewindGrayscale(context.client(), phase == 2 || phase == 4);
            syncLoop(context.client());
        }));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean canUseKeys = client.gui.screen() == null;
            boolean toggleDown = canUseKeys && InputConstants.isKeyDown(18);
            boolean cycleDown = canUseKeys && InputConstants.isKeyDown(19);
            if (toggleDown && !toggleWasDown) { hudEnabled = !hudEnabled; saveSettings(client); }
            if (cycleDown && !cycleWasDown) { density = (density + 1) % DENSITY.length; gentle = density == 1; saveSettings(client); }
            toggleWasDown = toggleDown; cycleWasDown = cycleDown;
            if (client.player == null || client.level == null) {
                setRewindGrayscale(client, false);
                stopLoop(client);
                if (client.player == null) { phase = 0; progress = 0; ticks = 0; cooldown = 0; }
            } else syncLoop(client);
            checkRewindGrayscale(client);
            if (phase == 3 && cooldown > 0 && System.currentTimeMillis() - receivedAt > 1000) {
                cooldown = Math.max(0, cooldown - 1); receivedAt = System.currentTimeMillis();
                if (cooldown == 0) phase = 0;
            }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, HUD_ID, EchoAnchorClient::renderHud);
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(EchoAnchorMod.MOD_ID, path); }
    private static void setRewindGrayscale(Minecraft client, boolean active) {
        if (active && !inRewindPhase) {
            rewindEffectFailed = false;
            rewindEffectCheckTicks = 0;
        }
        inRewindPhase = active;
        rewindEffectRequested = active && rewindGrayscale && client.player != null && client.level != null && !rewindEffectFailed;
        if (!rewindEffectRequested) {
            removeOwnPostEffect(client);
            return;
        }
        if (rewindEffectFailed) return;
        try {
            if (!client.getShaderManager().isPostEffectValid(REWIND_GRAYSCALE, LevelTargetBundle.MAIN_TARGETS)) {
                disableRewindGrayscale(client, "the post effect is unavailable");
                return;
            }
            if (!client.player.getActivePostEffects().contains(REWIND_GRAYSCALE)) {
                client.player.getActivePostEffects().add(REWIND_GRAYSCALE);
            }
        } catch (RuntimeException error) {
            disableRewindGrayscale(client, "the active renderer rejected the post effect");
        }
    }

    private static void checkRewindGrayscale(Minecraft client) {
        if (!rewindEffectRequested || rewindEffectFailed || client.player == null || client.level == null) return;
        if (++rewindEffectCheckTicks < 20) return;
        rewindEffectCheckTicks = 0;
        if (!client.gameRenderer.getAppliedPostEffects().contains(REWIND_GRAYSCALE)) {
            disableRewindGrayscale(client, "the active renderer did not apply the post effect");
        }
    }

    private static void disableRewindGrayscale(Minecraft client, String reason) {
        rewindEffectFailed = true;
        rewindEffectRequested = false;
        removeOwnPostEffect(client);
        if (!rewindEffectWarningLogged) {
            LOGGER.warn("Echo Anchor rewind grayscale disabled: {}. Gameplay remains available.", reason);
            rewindEffectWarningLogged = true;
        }
    }

    private static void removeOwnPostEffect(Minecraft client) {
        if (client.player != null) client.player.getActivePostEffects().removeIf(REWIND_GRAYSCALE::equals);
    }
    private static void registerParticle(SimpleParticleType type, int color, int life, float gravity) {
        ParticleProviderRegistry.getInstance().register(type, sprites -> (options, level, x, y, z, vx, vy, vz, random) -> {
            if (density == 0 || (density == 1 && random.nextInt(4) != 0) || (density == 2 && random.nextInt(2) != 0)) return null;
            float scale = gentle ? 0.72F : density == 3 ? 1.18F : 1.0F;
            return new ChronoParticle(level, x, y, z, vx * scale, vy * scale, vz * scale, sprites, color, Math.max(8, (int)(life * scale)), gravity);
        });
    }
    private static void renderHud(GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!hudEnabled || client.player == null || phase == 0) return;
        int w = client.getWindow().getGuiScaledWidth();
        int x = (w - 132) / 2, y = client.getWindow().getGuiScaledHeight() - 62;
        int color = rescue ? 0xFFFFB8E9 : 0xFF85F6EE;
        g.fill(x - 7, y - 7, x + 139, y + 31, 0xB80D1023);
        g.fill(x - 7, y - 7, x + 139, y - 6, 0xCC9B75D4);
        Identifier glyph = rescue ? GUI_RESCUE : phase == 3 ? GUI_COOLDOWN : phase == 2 ? GUI_REWIND : GUI_TIMELINE;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI, glyph, x, y, 0, 0, 16, 16, 16, 16);
        String label = switch (phase) { case 1 -> text("hud.echo_anchor.recording", "RECORDING"); case 2 -> text("hud.echo_anchor.rewinding", "REWIND"); case 3 -> text("hud.echo_anchor.cooldown", "COOLDOWN"); case 4 -> text("hud.echo_anchor.rescue", "RESCUE"); default -> ""; };
        g.text(client.font, label, x + 21, y + 1, color, true);
        if (phase == 3) g.text(client.font, cooldown + "s", x + 104, y + 1, 0xFFD9C8FF, true);
        else if (phase == 1 || phase == 2 || phase == 4) {
            int pct = Math.max(0, Math.min(100, progress));
            g.fill(x + 21, y + 12, x + 129, y + 18, 0xFF292540);
            g.fill(x + 22, y + 13, x + 22 + (int)(106 * pct / 100.0), y + 17, color);
            g.text(client.font, phase == 1 ? text("hud.echo_anchor.hint", "RMB to rewind") : (ticks / 20 + "s"), x + 21, y + 21, 0xFFD3D9F4, false);
        }
        if (gentle) g.blit(net.minecraft.client.renderer.RenderPipelines.GUI, GUI_GENTLE, x + 121, y + 1, 0, 0, 8, 8, 16, 16);
    }
    private static String text(String key, String fallback) { return net.minecraft.network.chat.Component.translatable(key).getString().equals(key) ? fallback : net.minecraft.network.chat.Component.translatable(key).getString(); }
    private static void syncLoop(Minecraft client) {
        boolean wants = (phase == 2 || phase == 4) && client.player != null && client.level != null;
        SoundManager manager = client.getSoundManager();
        if (wants && loop == null) { loop = new LoopSound(); manager.play(loop); }
        else if (!wants) stopLoop(client);
    }
    private static void stopLoop(Minecraft client) { if (loop != null) { client.getSoundManager().stop(loop); loop = null; } }
    private static Path config(Minecraft client) { return client.gameDirectory.toPath().resolve("config/echo_anchor/client.properties"); }
    private static void loadSettings() {
        Minecraft c = Minecraft.getInstance(); Properties p = new Properties(); Path f = config(c);
        try { if (Files.exists(f)) try (var in = Files.newInputStream(f)) { p.load(in); } hudEnabled = Boolean.parseBoolean(p.getProperty("hud", "true")); density = Math.max(0, Math.min(3, Integer.parseInt(p.getProperty("particleDensity", "2")))); gentle = Boolean.parseBoolean(p.getProperty("motionFriendly", "false")); rewindGrayscale = Boolean.parseBoolean(p.getProperty("rewindGrayscale", "true")); }
        catch (IOException | NumberFormatException ignored) { }
        if (!Files.exists(f)) saveSettings(c);
    }
    private static void saveSettings(Minecraft client) {
        Path f = config(client); Properties p = new Properties(); p.setProperty("hud", Boolean.toString(hudEnabled)); p.setProperty("particleDensity", Integer.toString(density)); p.setProperty("motionFriendly", Boolean.toString(gentle)); p.setProperty("rewindGrayscale", Boolean.toString(rewindGrayscale));
        try { Files.createDirectories(f.getParent()); try (var out = Files.newOutputStream(f)) { p.store(out, "Echo Anchor client accessibility and effects"); } } catch (IOException ignored) { }
    }
    private static final class LoopSound extends AbstractSoundInstance {
        LoopSound() { super(id("rewind_loop"), SoundSource.PLAYERS, RandomSource.create()); this.looping = true; this.relative = true; this.volume = 0.3F; this.pitch = 1.0F; }
    }
    private static final class ChronoParticle extends SimpleAnimatedParticle {
        ChronoParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, int color, int life, float gravity) {
            super(level, x, y, z, sprites, gravity); this.xd = vx; this.yd = vy; this.zd = vz; this.setColor(color); this.quadSize = 0.12F; this.lifetime = life; this.setSpriteFromAge(sprites);
        }
    }
}
