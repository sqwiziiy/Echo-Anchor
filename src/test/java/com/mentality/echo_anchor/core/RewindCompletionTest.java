package com.mentality.echo_anchor.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RewindCompletionTest {
    @Test void completedReturnAtOriginAllowsDecoy() {
        assertTrue(RewindCompletion.reachedOrigin(true, 0.0, 0.0, 0.0));
    }

    @Test void cancelledOrBlockedReturnNeverAllowsDecoy() {
        assertFalse(RewindCompletion.reachedOrigin(false, 0.0, 0.0, 0.0));
    }

    @Test void returnOutsideToleranceNeverAllowsDecoy() {
        assertFalse(RewindCompletion.reachedOrigin(true, 0.251, 0.0, 0.0));
    }

    @Test void nonFinitePositionNeverAllowsDecoy() {
        assertFalse(RewindCompletion.reachedOrigin(true, Double.NaN, 0.0, 0.0));
    }
}
