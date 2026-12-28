package com.offlinew.ocsreening.liveMatch;

/** Normalized mouth geometry derived from ML Kit Face Mesh landmarks. */
public final class MouthMetrics {
    public final float openingRatio;
    public final float openingPixels;
    public final float mouthWidthPixels;
    public final boolean faceDetected;

    public MouthMetrics(float ratio, float opening, float width, boolean detected) {
        openingRatio = ratio; openingPixels = opening; mouthWidthPixels = width; faceDetected = detected;
    }
    public static MouthMetrics noFace() { return new MouthMetrics(0, 0, 0, false); }
    public boolean isOpen(float threshold) { return faceDetected && openingRatio >= threshold; }
}
