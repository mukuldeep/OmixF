package com.offlinew.ocsreening.liveMatch;

import java.io.File;
import java.util.List;

public interface OralCaptureCallback {
    void onMouthMetrics(MouthMetrics metrics, int stableFrameCount, boolean ready);
    void onCaptureStarted();
    void onCaptureCompleted(List<File> images);
    void onError(Throwable error);
}
