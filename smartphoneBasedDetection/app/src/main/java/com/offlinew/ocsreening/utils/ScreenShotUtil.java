package com.offlinew.ocsreening.utils;


import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;

import androidx.core.content.FileProvider;

import com.offlinew.ocsreening.Log.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class ScreenShotUtil {

    public static String TAG = "ScreenShotUtil";

    public static Bitmap getBitmapFromView(View view) {
        // Measure and layout the view
        view.measure(
                View.MeasureSpec.makeMeasureSpec(view.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(view.getHeight(), View.MeasureSpec.EXACTLY)
        );
        view.layout(view.getLeft(), view.getTop(), view.getRight(), view.getBottom());

        // Create a bitmap with the same size as the view
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);

        // Draw the view into the canvas
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);

        return bitmap;
    }

    public static Bitmap getBitmapFromViewV2(View view) {
        // 1. Determine width and height safely
        int width = view.getWidth();
        int height = view.getHeight();

        // If the view hasn't been laid out yet, measure it based on its LayoutParams
        if (width <= 0 || height <= 0) {
            int widthSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);

            if (view.getLayoutParams() != null) {
                if (view.getLayoutParams().width > 0) {
                    widthSpec = View.MeasureSpec.makeMeasureSpec(view.getLayoutParams().width, View.MeasureSpec.EXACTLY);
                }
                if (view.getLayoutParams().height > 0) {
                    heightSpec = View.MeasureSpec.makeMeasureSpec(view.getLayoutParams().height, View.MeasureSpec.EXACTLY);
                }
            }

            view.measure(widthSpec, heightSpec);
            width = view.getMeasuredWidth();
            height = view.getMeasuredHeight();

            // Layout relative to (0,0) so it draws correctly from its top-left corner
            view.layout(0, 0, width, height);
        }

        // 2. Final safety check to prevent IllegalArgumentException
        if (width <= 0 || height <= 0) {
            return null;
        }

        // 3. Create bitmap and draw
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);

        return bitmap;
    }


    public static void getBitmapFromViewV3(View view, String msg){
        getBitmapFromViewSecure(view, new PixelCopyCallback() {
            @Override
            public void onBitmapReady(Bitmap bitmap) {
                shareScreenshot(view.getContext(), bitmap.copy(bitmap.getConfig(),true),msg);
            }

            @Override
            public void onError() {

            }
        });
    }

    public interface PixelCopyCallback {
        void onBitmapReady(Bitmap bitmap);
        void onError();
    }
    public static void getBitmapFromViewSecure(View view, PixelCopyCallback callback) {
        // 1. Safely extract the window from the view's context
        Window window = null;
        Context context = view.getContext();

        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                window = ((Activity) context).getWindow();
                break;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }

        // Fallback: If we couldn't find an Activity, check if the view is attached to a window surface
        if (window == null && view.isAttachedToWindow()) {
            // Only works if the view is fully rendered and attached
            try {
                // Alternatively, you can pass the Activity directly into this method to avoid the loop entirely!
            } catch (Exception e) {
                callback.onError();
                return;
            }
        }

        if (window == null) {
            callback.onError();
            return;
        }

        // 2. Create the bitmap matching the view size
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);

        // 3. Get the location of the view on the screen
        int[] location = new int[2];
        view.getLocationInWindow(location);

        Rect srcRect = new Rect(
                location[0],
                location[1],
                location[0] + view.getWidth(),
                location[1] + view.getHeight()
        );

        // 4. PixelCopy asynchronous API
        PixelCopy.request(window, srcRect, bitmap, copyResult -> {
            if (copyResult == PixelCopy.SUCCESS) {
                callback.onBitmapReady(bitmap);
            } else {
                callback.onError();
            }
        }, new Handler(Looper.getMainLooper()));
    }
    public static boolean saveBitmapToFile(Bitmap bitmap, File file) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {}
            }
        }
    }


    public static void captureAndShareScreenshot(Context context, View view, String textToShare) {
        // Step 1: Capture bitmap
        Bitmap bitmap = getBitmapFromViewV2(view);

        shareScreenshot(context,bitmap,textToShare);

    }

    public static void shareScreenshot(Context context, Bitmap bitmap, String textToShare){
        if (bitmap == null) {
            //Toast.makeText(this, "Failed to capture screenshot", Toast.LENGTH_SHORT).show();
            Log.e(TAG,"Failed to capture screenshot" );
            return;
        }

        // Step 2: Save to cache directory
        File cachePath = new File(context.getCacheDir(), "images");
        cachePath.mkdirs(); // create folder if not exists
        File file = new File(cachePath, "screenshot_"+RandomNumberUtil.randomNumberBetween(200000,938648)+".png");

        boolean success = saveBitmapToFile(bitmap, file);
        if (!success) {
            //Toast.makeText(this, "Failed to save screenshot", Toast.LENGTH_SHORT).show();
            Log.e(TAG,"Failed to save screenshot");
            return;
        }

        // Step 3: Get URI using FileProvider
        Uri uri = FileProvider.getUriForFile(context,context.getPackageName() + ".provider", file);

        // Step 4: Share intent
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("image/*");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.putExtra(Intent.EXTRA_TEXT, textToShare);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        context.startActivity(Intent.createChooser(shareIntent, "Share Screenshot via"));
    }






}
