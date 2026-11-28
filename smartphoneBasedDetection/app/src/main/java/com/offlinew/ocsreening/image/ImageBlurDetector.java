package com.offlinew.ocsreening.image;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;


/**
 *
 * ## Usage
 * double blurScore = BlurDetector.measureBlur(bitmap);
 * if (blurScore < 1000) {
 *     Log.d("BlurDetection", "Image is blurry. Score: " + blurScore);
 * } else {
 *     Log.d("BlurDetection", "Image is sharp. Score: " + blurScore);
 * }
 */
//todo test iff this working
// https://chatgpt.com/c/68757da3-e39c-800c-82b9-f9a6e2905bc0
public class ImageBlurDetector {

    // Laplacian kernel for edge detection
    private static final int[][] LAPLACIAN_KERNEL = {
            { 0,  1,  0},
            { 1, -4,  1},
            { 0,  1,  0}
    };

    public static double measureBlur(String imgFilePathFull) {

        Bitmap bitmap = BitmapFactory.decodeFile(imgFilePathFull);

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        double[][] gray = new double[width][height];
        double[][] laplacian = new double[width][height];

        // Step 1: Convert to grayscale
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int pixel = bitmap.getPixel(x, y);
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;
                gray[x][y] = 0.299 * r + 0.587 * g + 0.114 * b;  // luminance
            }
        }

        // Step 2: Apply Laplacian kernel
        for (int x = 1; x < width - 1; x++) {
            for (int y = 1; y < height - 1; y++) {
                double sum = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        sum += gray[x + dx][y + dy] * LAPLACIAN_KERNEL[dx + 1][dy + 1];
                    }
                }
                laplacian[x][y] = sum;
            }
        }

        // Step 3: Calculate variance
        double sum = 0, sumSq = 0;
        int count = 0;
        for (int x = 1; x < width - 1; x++) {
            for (int y = 1; y < height - 1; y++) {
                double value = laplacian[x][y];
                sum += value;
                sumSq += value * value;
                count++;
            }
        }

        double mean = sum / count;
        return (sumSq / count) - (mean * mean);
    }
}

