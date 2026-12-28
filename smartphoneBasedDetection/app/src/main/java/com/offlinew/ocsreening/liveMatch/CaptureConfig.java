package com.offlinew.ocsreening.liveMatch;

public final class CaptureConfig {
    public final float openRatioThreshold;
    public final int stableFramesRequired;
    public final int shotCount;
    public final long interShotDelayMs;
    public final long captureCooldownMs;

    private CaptureConfig(Builder b) {
        openRatioThreshold=b.threshold; stableFramesRequired=b.stableFrames;
        shotCount=b.shots; interShotDelayMs=b.delay; captureCooldownMs=b.cooldown;
    }
    public static class Builder {
        private float threshold=0.9f;
        private int stableFrames=8, shots=3;
        private long delay=450, cooldown=5000;
        public Builder setOpenRatioThreshold(float v){threshold=v;return this;}
        public Builder setStableFramesRequired(int v){stableFrames=v;return this;}
        public Builder setShotCount(int v){shots=v;return this;}
        public Builder setInterShotDelayMs(long v){delay=v;return this;}
        public Builder setCaptureCooldownMs(long v){cooldown=v;return this;}
        public CaptureConfig build(){
            if(threshold<=0 || stableFrames<1 || shots<1 || delay<0 || cooldown<0)
                throw new IllegalArgumentException("Invalid capture configuration");
            return new CaptureConfig(this);
        }
    }
}
