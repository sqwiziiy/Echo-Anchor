package com.mentality.echo_anchor.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailTest {
    private static TrailPoint p(int i) { return new TrailPoint(i, i * 2, -i, i, 0, i); }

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
        assertEquals(-5.0, mid.z()); assertEquals(5.0F, mid.yaw());
        assertEquals(5L, mid.tick());
    }
}
