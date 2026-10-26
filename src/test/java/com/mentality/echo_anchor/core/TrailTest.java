package com.mentality.echo_anchor.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailTest {
    private static TrailPoint p(int i) { return new TrailPoint(i, i * 2, -i, i, i, 0, i, 0.5F, TrailPoint.ON_GROUND, i); }

    @Test void storesChronologicalSamplesAndReplaysNewestToOldest() {
        Trail trail = new Trail();
        for (int i = 0; i < 40; i++) trail.add(p(i));
        assertEquals(40, trail.size());
        assertEquals(39, trail.fromNewest(0).x());
        assertEquals(0, trail.fromNewest(39).x());
        assertEquals(19.5, trail.fromNewest(19.5).x());
    }

    @Test void enforcesHardBoundAndRetainsMostRecentPath() {
        Trail trail = new Trail();
        for (int i = 0; i < Trail.MAX_SAMPLES + 17; i++) trail.add(p(i));
        assertEquals(Trail.MAX_SAMPLES, trail.size());
        assertEquals(17, trail.get(0).x());
        assertEquals(Trail.MAX_SAMPLES + 16, trail.get(Trail.MAX_SAMPLES - 1).x());
    }

    @Test void rejectsInvalidIndexes() {
        Trail trail = new Trail();
        trail.add(p(0));
        assertThrows(IndexOutOfBoundsException.class, () -> trail.get(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> trail.get(1));
    }
    @Test void clampsReverseSamplingAndKeepsSnapshotImmutable() {
        Trail trail = new Trail(); trail.add(p(4)); trail.add(p(8));
        assertEquals(4, trail.fromNewest(999).x());
        assertEquals(8, trail.fromNewest(-2).x());
        assertThrows(UnsupportedOperationException.class, () -> trail.snapshot().clear());
    }

    @Test void interpolatesEveryCoordinateForDecoyPlayback() {
        TrailPoint mid = TrailPoint.lerp(p(0), p(10), 0.5);
        assertEquals(5.0, mid.x()); assertEquals(10.0, mid.y());
        assertEquals(-5.0, mid.z()); assertEquals(5.0F, mid.bodyYaw());
        assertEquals(5L, mid.tick());
    }

    @Test void interpolatesYawAcrossZeroUsingTheShortestArc() {
        TrailPoint a = new TrailPoint(0, 0, 0, 359, 350, 10, 1, 0, 0, 0);
        TrailPoint b = new TrailPoint(0, 0, 0, 1, 10, -10, 1, 0, 0, 1);
        TrailPoint mid = TrailPoint.lerp(a, b, 0.5);
        assertEquals(0.0F, mid.bodyYaw(), 0.001F);
        assertEquals(0.0F, mid.headYaw(), 0.001F);
        assertEquals(0.0F, mid.pitch(), 0.001F);
    }

    @Test void keepsHeadAndBodyYawIndependentWhenPlayerTurnsOnlyTheirHead() {
        TrailPoint mid = TrailPoint.lerp(new TrailPoint(0, 0, 0, 30, 30, 0, 0, 0, 0, 0),
                new TrailPoint(0, 0, 0, 30, 90, 0, 0, 0, 0, 1), 0.5);
        assertEquals(30, mid.bodyYaw());
        assertEquals(60, mid.headYaw());
    }

    @Test void preservesRecordedFacingWhilePositionMovesSideways() {
        TrailPoint mid = TrailPoint.lerp(new TrailPoint(0, 0, 0, 90, 90, 0, 0, 0, 0, 0),
                new TrailPoint(1, 0, 0, 90, 90, 0, 0, 0, 0, 1), 0.5);
        assertEquals(0.5, mid.x());
        assertEquals(90, mid.bodyYaw());
        assertEquals(90, mid.headYaw());
    }

    @Test void interpolatesLocomotionAndSelectsDiscretePoseAtSampleBoundary() {
        TrailPoint a = new TrailPoint(0, 0, 0, 0, 0, 0, 2, 0.2F, TrailPoint.ON_GROUND, 0);
        TrailPoint b = new TrailPoint(0, 1, 0, 0, 0, 0, 4, 0.8F,
                TrailPoint.SPRINTING | TrailPoint.CROUCHING, 1);
        TrailPoint before = TrailPoint.lerp(a, b, 0.49);
        TrailPoint after = TrailPoint.lerp(a, b, 0.51);
        assertEquals(2.98F, before.walkPosition(), 0.001F);
        assertEquals(0.494F, before.walkSpeed(), 0.001F);
        assertTrue(before.hasPose(TrailPoint.ON_GROUND));
        assertTrue(after.hasPose(TrailPoint.SPRINTING));
        assertTrue(after.hasPose(TrailPoint.CROUCHING));
    }

    @Test void clampsInterpolationAndWalkSpeed() {
        TrailPoint from = new TrailPoint(1, 2, 3, 0, 0, -80, 0, -4, 0, 4);
        TrailPoint to = new TrailPoint(5, 6, 7, 180, -180, 80, 8, 4, 0, 8);
        TrailPoint start = TrailPoint.lerp(from, to, -100);
        assertEquals(from.x(), start.x());
        assertEquals(from.bodyYaw(), start.bodyYaw());
        assertEquals(0.0F, start.walkSpeed());
        TrailPoint end = TrailPoint.lerp(from, to, 100);
        assertEquals(to.x(), end.x());
        assertEquals(1.0F, end.walkSpeed());
    }

    @Test void idleHumanoidLimbAnimationKeepsFiniteModelDivisorAndZeroSwing() {
        float idleWalkSpeed = 0.0F;
        assertEquals(1.0F, TrailPoint.HUMANOID_MODEL_SPEED_VALUE);
        assertEquals(0.0F, idleWalkSpeed / TrailPoint.HUMANOID_MODEL_SPEED_VALUE);
        assertTrue(Float.isFinite(idleWalkSpeed / TrailPoint.HUMANOID_MODEL_SPEED_VALUE));

        TrailPoint invalid = new TrailPoint(0, 0, 0, 0, 0, 0, 0, Float.NaN, 0, 0);
        assertEquals(0.0F, TrailPoint.lerp(invalid, invalid, 0.5).walkSpeed());
    }

    @Test void wrapsHalfTurnConsistentlyAndKeepsFlagsWithinRecordedBits() {
        assertEquals(-90.0F, TrailPoint.angleLerp(0, 180, 0.5F));
        TrailPoint sample = new TrailPoint(0, 0, 0, 0, 0, 0, 0, 0, 31, 0);
        assertTrue(sample.hasPose(TrailPoint.FALL_FLYING));
        assertFalse(sample.hasPose(1 << 5));
    }
}
