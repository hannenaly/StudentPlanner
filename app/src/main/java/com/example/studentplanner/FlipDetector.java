package com.example.studentplanner;

/** Decides from accelerometer readings whether the phone is lying on its face. */
public class FlipDetector {

    private static final long FLIP_DELAY_MS = 700;
    private static final long LIFT_DELAY_MS = 300;

    private boolean faceDown = false;
    private long changeStartedAt = -1;

    public boolean update(float x, float y, float z, long nowMs) {
        boolean wantsChange;

        if (faceDown) {
            // Small bumps on the desk must not pause the timer.
            wantsChange = z > -6f;
        } else {
            wantsChange = z < -8.5f && Math.abs(x) < 3.5f && Math.abs(y) < 3.5f;
        }

        if (!wantsChange) {
            changeStartedAt = -1;
        } else if (changeStartedAt < 0) {
            changeStartedAt = nowMs;
        } else if (nowMs - changeStartedAt >= (faceDown ? LIFT_DELAY_MS : FLIP_DELAY_MS)) {
            faceDown = !faceDown;
            changeStartedAt = -1;
        }

        return faceDown;
    }

    public void reset() {
        faceDown = false;
        changeStartedAt = -1;
    }
}