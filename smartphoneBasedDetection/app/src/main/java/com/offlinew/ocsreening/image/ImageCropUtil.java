package com.offlinew.ocsreening.image;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;

import com.offlinew.ocsreening.Log.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class ImageCropUtil {
    private static String TAG = "ImageCropUtil";

    /**
     * Crops an image using a bounding rectangle.
     *
     * @param imagePath Absolute path to the image file.
     * @param rect      Bounding rectangle to crop (in pixels).
     * @return Cropped Bitmap, or null if operation fails.
     */
    public static Bitmap cropImage(String imagePath, Rect rect) {
        if (imagePath == null || rect == null) return null;

        File imageFile = new File(imagePath);
        if (!imageFile.exists()) return null;

        // Decode the full image
        Bitmap originalBitmap = BitmapFactory.decodeFile(imagePath);
        if (originalBitmap == null) return null;

        // Ensure rect is within bounds
        int x = Math.max(0, rect.left);
        int y = Math.max(0, rect.top);
        int width = Math.min(rect.width(), originalBitmap.getWidth() - x);
        int height = Math.min(rect.height(), originalBitmap.getHeight() - y);

        // Crop the bitmap
        Bitmap croppedBitmap = Bitmap.createBitmap(originalBitmap, x, y, width, height);
        originalBitmap.recycle(); // Optional: release memory
        return croppedBitmap;
    }

    public static Bitmap cropImage(Bitmap originalBitmapX, Rect rect) {
        Bitmap originalBitmap = originalBitmapX.copy(originalBitmapX.getConfig(),true);
        if (originalBitmap == null) return null;

        // Ensure rect is within bounds
        int x = Math.max(0, rect.left);
        int y = Math.max(0, rect.top);
        int width = Math.min(rect.width(), originalBitmap.getWidth() - x);
        int height = Math.min(rect.height(), originalBitmap.getHeight() - y);

        // Crop the bitmap
        Bitmap croppedBitmap = Bitmap.createBitmap(originalBitmap, x, y, width, height);
        //originalBitmap.recycle(); // Optional: release memory
        return croppedBitmap;
    }


    /**
     * Crops an image and saves the result to a specified output path.
     *
     * @param inputImagePath  Path to the input image.
     * @param rect            Bounding rectangle to crop (in pixels).
     * @param outputImagePath Path where cropped image will be saved.
     * @return true if saved successfully, false otherwise.
     */
    public static boolean cropAndSave(String inputImagePath, Rect rect, String outputImagePath) {
        Bitmap croppedBitmap = cropImage(inputImagePath, rect);
        if (croppedBitmap == null) return false;

        File outFile = new File(outputImagePath);
        FileOutputStream outStream = null;

        try {
            outStream = new FileOutputStream(outFile);
            boolean success = croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 100, outStream);
            outStream.flush();
            return success;
        } catch (IOException e) {
            Log.e(TAG, "Error saving cropped image: " + e.getMessage());
            return false;
        } finally {
            try {
                if (outStream != null) outStream.close();
            } catch (IOException ignored) {}
            croppedBitmap.recycle();
        }
    }

}



