package com.mentality.echo_anchor.core;

/** The decoy is eligible only after a completed, validated return to the recording origin. */
public final class RewindCompletion {
    public static final double ORIGIN_TOLERANCE_SQUARED = 0.0625; // 0.25 blocks

    private RewindCompletion() { }

    public static boolean reachedOrigin(boolean rewindCompleted, double dx, double dy, double dz) {
        if (!rewindCompleted || !Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) return false;
        return dx * dx + dy * dy + dz * dz <= ORIGIN_TOLERANCE_SQUARED;
    }
}
