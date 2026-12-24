package com.mosquee.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IqamaSoundDetectorTest {

    private final IqamaSoundDetector detector = new IqamaSoundDetector(25);

    private boolean feed(int samples, int level, long from) {
        boolean fired = false;
        for (int i = 0; i < samples; i++) {
            fired |= detector.onLevel(level, from + i * 100L);
        }
        return fired;
    }

    @Test
    void shouldIgnoreSoundDuringTheFirstThirtySeconds() {
        assertFalse(feed(300, 100, 0));
    }

    @Test
    void shouldRequireContinuousLoudSound() {
        detector.onLevel(0, 0);
        assertFalse(feed(14, 80, 30_000));
        assertFalse(detector.onLevel(10, 31_400)); // silence : on repart de zero
        assertFalse(feed(14, 80, 31_500));
        assertTrue(detector.onLevel(25, 32_900));
    }

    @Test
    void shouldStartOverAfterReset() {
        detector.onLevel(0, 0);
        feed(14, 80, 30_000);
        detector.reset();
        assertFalse(feed(20, 80, 40_000));
    }
}
