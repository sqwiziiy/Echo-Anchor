package com.mentality.echo_anchor.client;

import com.mentality.echo_anchor.EchoProjectionEntity;
import com.mentality.echo_anchor.EchoAnchorMod;
import com.mentality.echo_anchor.core.TrailPoint;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Uses Minecraft's own full player geometry and skin UVs, tinted as a translucent echo. */
public final class EchoProjectionRenderer extends EntityRenderer<EchoProjectionEntity, EchoProjectionRenderer.State> {
    private final PlayerModel wideModel;
    private final PlayerModel slimModel;
    private final AvatarRenderState playerModelState = new AvatarRenderState();

    public EchoProjectionRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wideModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slimModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.shadowRadius = 0.0F;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(EchoProjectionEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.decoy = entity.isDecoy();
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yRotO, entity.getReplayBodyYaw());
        float headYaw = Mth.rotLerp(partialTicks, entity.getOldReplayHeadYaw(), entity.getReplayHeadYaw());
        state.yRot = Mth.wrapDegrees(headYaw - state.bodyRot);
        state.xRot = Mth.lerp(partialTicks, entity.getXRot(), entity.getReplayPitch());
        state.walkAnimationPos = Mth.lerp(partialTicks, entity.getOldWalkPosition(), entity.getWalkPosition());
        state.walkAnimationSpeed = entity.getWalkSpeed();
        state.crouching = entity.hasReplayPose(TrailPoint.CROUCHING);
        state.swimming = entity.hasReplayPose(TrailPoint.SWIMMING);
        state.fallFlying = entity.hasReplayPose(TrailPoint.FALL_FLYING);
        state.skin = DefaultPlayerSkin.get(entity.getSkinOwner());
    }

    @Override public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        // Keep the camera clear when the owner's afterimage begins at the rewind origin.
        if (camera.isFirstPerson && camera.pos.distanceToSqr(state.x, state.y + 1.0, state.z) < 0.9) return;
        float fadeIn = Mth.clamp(state.ageInTicks / 4.0F, 0.0F, 1.0F);
        float fadeOut = state.decoy ? Mth.clamp((120.0F - state.ageInTicks) / 14.0F, 0.0F, 1.0F) : Mth.clamp((45.0F - state.ageInTicks) / 12.0F, 0.0F, 1.0F);
        int alpha = Math.round((state.decoy ? 0.52F : 0.40F) * fadeIn * fadeOut * 255.0F);
        if (alpha < 3) return;
        Identifier skin = Identifier.fromNamespaceAndPath(EchoAnchorMod.MOD_ID,
                state.decoy ? "entity/echo_projection_cyan" : "entity/echo_projection_violet");
        PlayerModel model = state.skin.model() == PlayerModelType.SLIM ? slimModel : wideModel;
        playerModelState.skin = state.skin;
        playerModelState.ageInTicks = state.ageInTicks;
        playerModelState.bodyRot = state.bodyRot;
        playerModelState.yRot = state.yRot;
        playerModelState.xRot = state.xRot;
        playerModelState.walkAnimationPos = state.walkAnimationPos;
        playerModelState.walkAnimationSpeed = Mth.clamp(Float.isFinite(state.walkAnimationSpeed) ? state.walkAnimationSpeed : 0.0F, 0.0F, 1.0F);
        // Minecraft 26.3's HumanoidModel divides each limb swing by speedValue.
        // Tying the divisor to walk speed made 0 / 0 at idle, yielding NaN limb rotations
        // and silently dropping both arm and leg geometry from the submitted model.
        playerModelState.speedValue = TrailPoint.HUMANOID_MODEL_SPEED_VALUE;
        playerModelState.isSpectator = false;
        playerModelState.isCrouching = state.crouching;
        playerModelState.isVisuallySwimming = state.swimming;
        playerModelState.isFallFlying = state.fallFlying;
        playerModelState.showHat = playerModelState.showJacket = playerModelState.showLeftPants = playerModelState.showRightPants = true;
        playerModelState.showLeftSleeve = playerModelState.showRightSleeve = true;
        model.setupAnim(playerModelState);
        poseStack.pushPose();
        poseStack.rotateAround(Axis.YP.rotationDegrees(180.0F - state.bodyRot), 0.0F, 0.0F, 0.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0, -1.501, 0.0);
        int color = (alpha << 24) | 0x00FFFFFF;
        collector.submitModel(model, playerModelState, poseStack, model.renderType(skin), state.lightCoords, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, color, null, 0);
        poseStack.popPose();
    }

    public static final class State extends EntityRenderState {
        public boolean decoy;
        public PlayerSkin skin;
        public float bodyRot, yRot, xRot, walkAnimationPos, walkAnimationSpeed;
        public boolean crouching, swimming, fallFlying;
    }
}
