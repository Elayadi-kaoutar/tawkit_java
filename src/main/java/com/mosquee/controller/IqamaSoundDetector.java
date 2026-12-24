package com.mosquee.controller;

/** Decide, a partir du niveau sonore, s'il faut declencher l'iqama. */
final class IqamaSoundDetector {

    static final long ADHAN_GRACE_MILLIS = 30_000;
    static final int LOUD_SAMPLES_REQUIRED = 15; // 15 x 100 ms

    private final int threshold;
    private long waitingSince = -1;
    private int loud;

    IqamaSoundDetector(int threshold) {
        this.threshold = threshold;
    }

    /** A appeler hors du compte a rebours d'iqama. */
    void reset() {
        waitingSince = -1;
        loud = 0;
    }

    /** A appeler pour chaque mesure pendant le compte a rebours d'iqama. */
    boolean onLevel(int level, long nowMillis) {
        if (waitingSince < 0) {
            waitingSince = nowMillis;
        }
        if (nowMillis - waitingSince < ADHAN_GRACE_MILLIS) {
            return false;
        }
        loud = level >= threshold ? loud + 1 : 0;
        return loud >= LOUD_SAMPLES_REQUIRED;
    }
}
