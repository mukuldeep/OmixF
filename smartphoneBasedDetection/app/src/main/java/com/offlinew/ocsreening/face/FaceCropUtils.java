package com.offlinew.ocsreening.face;

import android.graphics.Bitmap;
import android.graphics.Rect;

public class FaceCropUtils {

    /**
     * Expands a detected face bounding box into a square portrait crop.
     *
     * @param bitmap Source image
     * @param face   Face bounding box
     * @return Expanded square bounding box
     */
    public static Rect getPortraitBoundingBox(Bitmap bitmap, Rect face){
        return getPortraitBoundingBox(bitmap,face,2.2f);
    }
    public static Rect getPortraitBoundingBox(Bitmap bitmap, Rect face, float x) {

        int imgW = bitmap.getWidth();
        int imgH = bitmap.getHeight();

        float faceW = face.width();
        float faceH = face.height();

        // Use the larger dimension of the face
        float faceSize = Math.max(faceW, faceH);

        // Amount of surrounding context.
        // 2.2f works well for most frontal faces.
        float cropSize = faceSize * x;//* 2.2f;

        // Face center
        float cx = face.centerX();

        // Move crop slightly downward so more forehead and shoulders fit.
        float cy = face.centerY() + faceH * 0.12f;

        int left   = Math.round(cx - cropSize / 2f);
        int top    = Math.round(cy - cropSize / 2f);
        int right  = Math.round(cx + cropSize / 2f);
        int bottom = Math.round(cy + cropSize / 2f);

        // Shift into image if necessary
        if (left < 0) {
            right -= left;
            left = 0;
        }

        if (top < 0) {
            bottom -= top;
            top = 0;
        }

        if (right > imgW) {
            left -= (right - imgW);
            right = imgW;
        }

        if (bottom > imgH) {
            top -= (bottom - imgH);
            bottom = imgH;
        }

        left = Math.max(0, left);
        top = Math.max(0, top);
        right = Math.min(imgW, right);
        bottom = Math.min(imgH, bottom);

        // Final square adjustment
        int w = right - left;
        int h = bottom - top;
        int size = Math.min(w, h);

        int extraW = w - size;
        int extraH = h - size;

        left += extraW / 2;
        right = left + size;

        top += extraH / 2;
        bottom = top + size;

        return new Rect(left, top, right, bottom);
    }
}