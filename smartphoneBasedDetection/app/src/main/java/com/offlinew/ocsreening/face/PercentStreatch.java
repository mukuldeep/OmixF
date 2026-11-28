package com.offlinew.ocsreening.face;

public class PercentStreatch {


    public static float stretchPercentage(float value) {
        value = Math.max(0f, Math.min(100f, value));

        // Don't modify values <= 50
        if (value <= 50f)
            return value;

        // Normalize to 0..1
        float t = (value - 50f) / 50f;

        // Power < 1 expands values toward 100.
        // 0.5 = sqrt, 0.6 gives a slightly milder effect.
        float exponent = 0.2f;

        return 50f + 50f * (float) Math.pow(t, exponent);
    }
}
