package com.offlinew.ocsreening.compOCScreening;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.util.List;

public class MatchAnimator {

    public interface Callback {
        void onFinished();
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable runnable;
    private boolean running = false;

    /**
     * @param imageView     ImageView to animate.
     * @param images        Candidate images.
     * @param totalDuration Total animation duration (ms).
     * @param startDelay    Initial delay between images (ms). e.g. 25
     * @param endDelay      Final delay before stopping (ms). e.g. 350
     * @param callback      Called when animation finishes.
     */
    public void start(
            ImageView imageView,
            List<Bitmap> images,
            long totalDuration,
            long startDelay,
            long endDelay,
            Callback callback) {

        stop();

        if (images == null || images.isEmpty())
            return;

        running = true;

        long startTime = System.currentTimeMillis();

        runnable = new Runnable() {

            int index = 0;

            @Override
            public void run() {

                if (!running)
                    return;

                long elapsed = System.currentTimeMillis() - startTime;
                float progress = Math.min(1f, elapsed / (float) totalDuration);

                // Ease-out interpolation
                float eased = 1f - (1f - progress) * (1f - progress);

                long delay = (long) (startDelay +
                        (endDelay - startDelay) * eased);

                imageView.setImageBitmap(images.get(index));

                index = (index + 1) % images.size();

                if (elapsed >= totalDuration) {

                    running = false;

                    // Show final image (best match should be last in list)
                    imageView.setImageBitmap(images.get(images.size() - 1));

                    if (callback != null)
                        callback.onFinished();

                    return;
                }

                handler.postDelayed(this, delay);
            }
        };

        handler.post(runnable);
    }

    public void stop() {
        running = false;
        if (runnable != null)
            handler.removeCallbacks(runnable);
    }
}