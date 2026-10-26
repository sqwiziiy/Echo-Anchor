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

/** A non-interactive, server-positioned visual echo. It carries no inventory or AI. */
public final class EchoProjectionEntity extends Entity {
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> SKIN_ID = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> WALK_SPEED = SynchedEntityData.defineId(EchoProjectionEntity.class, EntityDataSerializers.FLOAT);
    // 0 = rewind afterimage, 1 = completed-route decoy.
    public EchoProjectionEntity(EntityType<? extends EchoProjectionEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(PHASE, (byte) 0).define(SKIN_ID, "").define(WALK_SPEED, 0.0F); }
    public void setDecoy(boolean decoy) { getEntityData().set(PHASE, (byte) (decoy ? 1 : 0)); }
    public boolean isDecoy() { return getEntityData().get(PHASE) == 1; }
    public void setSkinOwner(UUID owner) { getEntityData().set(SKIN_ID, owner.toString()); }
    public UUID getSkinOwner() { try { return UUID.fromString(getEntityData().get(SKIN_ID)); } catch (IllegalArgumentException e) { return getUUID(); } }
    public void setWalkSpeed(float speed) { getEntityData().set(WALK_SPEED, Math.max(0.0F, Math.min(1.0F, speed))); }
    public float getWalkSpeed() { return getEntityData().get(WALK_SPEED); }
    @Override protected void readAdditionalSaveData(ValueInput input) { }
    @Override protected void addAdditionalSaveData(ValueOutput output) { }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith(Entity other) { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
}
