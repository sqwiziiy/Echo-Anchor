package com.mentality.echo_anchor;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.UUID;
import com.mentality.echo_anchor.core.TrailPoint;

/** A non-interactive, server-positioned visual echo. It carries no inventory or AI. */
public final class EchoProjectionEntity extends Entity {
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> SKIN_ID = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> WALK_SPEED = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BODY_YAW = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEAD_YAW = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> REPLAY_PITCH = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WALK_POSITION = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> POSE_FLAGS = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.BYTE);
    private float oldHeadYaw, oldWalkPosition;
    // 0 = rewind afterimage, 1 = completed-route decoy.
    public EchoProjectionEntity(EntityType<? extends EchoProjectionEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PHASE, (byte) 0).define(SKIN_ID, "").define(WALK_SPEED, 0.0F)
                .define(BODY_YAW, 0.0F).define(HEAD_YAW, 0.0F).define(REPLAY_PITCH, 0.0F)
                .define(WALK_POSITION, 0.0F).define(POSE_FLAGS, (byte) TrailPoint.ON_GROUND);
    }
    public void setDecoy(boolean decoy) { getEntityData().set(PHASE, (byte) (decoy ? 1 : 0)); }
    public boolean isDecoy() { return getEntityData().get(PHASE) == 1; }
    public void setSkinOwner(UUID owner) { getEntityData().set(SKIN_ID, owner.toString()); }
    public UUID getSkinOwner() { try { return UUID.fromString(getEntityData().get(SKIN_ID)); } catch (IllegalArgumentException e) { return getUUID(); } }
    public void setWalkSpeed(float speed) { getEntityData().set(WALK_SPEED, Math.max(0.0F, Math.min(1.0F, speed))); }
    public float getWalkSpeed() { return getEntityData().get(WALK_SPEED); }
    public void setReplayPose(TrailPoint point) {
        getEntityData().set(BODY_YAW, point.bodyYaw());
        getEntityData().set(HEAD_YAW, point.headYaw());
        getEntityData().set(REPLAY_PITCH, point.pitch());
        getEntityData().set(WALK_POSITION, point.walkPosition());
        getEntityData().set(WALK_SPEED, Math.max(0.0F, Math.min(1.0F, point.walkSpeed())));
        getEntityData().set(POSE_FLAGS, (byte) point.poseFlags());
        setYRot(point.bodyYaw());
        setXRot(point.pitch());
    }
    public float getReplayBodyYaw() { return getEntityData().get(BODY_YAW); }
    public float getReplayHeadYaw() { return getEntityData().get(HEAD_YAW); }
    public float getReplayPitch() { return getEntityData().get(REPLAY_PITCH); }
    public float getOldReplayHeadYaw() { return oldHeadYaw; }
    public float getWalkPosition() { return getEntityData().get(WALK_POSITION); }
    public float getOldWalkPosition() { return oldWalkPosition; }
    public boolean hasReplayPose(int flag) { return (getEntityData().get(POSE_FLAGS) & flag) != 0; }

    @Override public void tick() {
        oldHeadYaw = getReplayHeadYaw();
        oldWalkPosition = getWalkPosition();
        super.tick();
    }
    @Override protected void readAdditionalSaveData(ValueInput input) { }
    @Override protected void addAdditionalSaveData(ValueOutput output) { }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith(Entity other) { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
}
