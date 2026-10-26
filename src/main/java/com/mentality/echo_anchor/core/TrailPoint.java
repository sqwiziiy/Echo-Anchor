package com.mentality.echo_anchor.core;

/** One bounded, transient sample of the owner's route and renderable pose. */
public record TrailPoint(double x, double y, double z, float bodyYaw, float headYaw, float pitch,
                         float walkPosition, float walkSpeed, int poseFlags, long tick) {
    /** HumanoidModel divides limb swing by this normalization value; it is not the walk speed. */
    public static final float HUMANOID_MODEL_SPEED_VALUE = 1.0F;
    public static final int ON_GROUND = 1;
    public static final int CROUCHING = 1 << 1;
    public static final int SPRINTING = 1 << 2;
    public static final int SWIMMING = 1 << 3;
    public static final int FALL_FLYING = 1 << 4;

    public boolean hasPose(int flag) { return (poseFlags & flag) != 0; }

    /** Interpolates angles along the shortest arc and clamps all untrusted interpolation input. */
    public static TrailPoint lerp(TrailPoint a, TrailPoint b, double amount) {
        float t = (float) Math.max(0.0, Math.min(1.0, amount));
        return new TrailPoint(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t),
                angleLerp(a.bodyYaw, b.bodyYaw, t), angleLerp(a.headYaw, b.headYaw, t),
                lerp(a.pitch, b.pitch, t), lerp(a.walkPosition, b.walkPosition, t),
                finiteClamp(lerp(a.walkSpeed, b.walkSpeed, t), 0.0F, 1.0F),
                t < 0.5F ? a.poseFlags : b.poseFlags,
                a.tick + Math.round((b.tick - a.tick) * (double) t));
    }

    public static float angleLerp(float from, float to, float amount) {
        float t = finiteClamp(amount, 0.0F, 1.0F);
        float delta = ((to - from + 180.0F) % 360.0F + 360.0F) % 360.0F - 180.0F;
        return wrapDegrees(from + delta * t);
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }
    private static float lerp(float from, float to, float t) { return from + (to - from) * t; }
    private static double lerp(double from, double to, float t) { return from + (to - from) * t; }
    private static float finiteClamp(float value, float min, float max) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : min;
    }
}
