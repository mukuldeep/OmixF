package com.offlinew.ocsreening.faceDetection;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.offlinew.ocsreening.Log.Log;
import com.offlinew.ocsreening.file.ExternalFileHandler;
import com.offlinew.ocsreening.file.InternalFileHandler;
import com.offlinew.ocsreening.image.ImageCropUtil;
import com.offlinew.ocsreening.utils.RandomNumberUtil;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class ImageFacesDetector {

    private static String TAG = "ImageFacesDetector";
    Context context;
    InternalFileHandler ifh;
    OnImageFacesDetectorListener listener;
    JSONObject resSoFar;

    //FaceDataDB faceDataDB;

    public interface OnImageFacesDetectorListener {
        void onImageFacesDetected(int statusCode,Bitmap bitmap,List<Face> faces, String key);
    }

    public ImageFacesDetector(Context context, OnImageFacesDetectorListener listener){
        this.context = context;
        this.listener = listener;
        ifh = new InternalFileHandler(context);
        resSoFar = new JSONObject();
        //faceDataDB = new FaceDataDB(context);
    }

    public void detectFacesAsync(Bitmap bitmapX, String key){
        Bitmap bitmap = bitmapX.copy(bitmapX.getConfig(),true);

        InputImage inputImage = null;
        try {
            inputImage = InputImage.fromBitmap(bitmap,0);
        } catch (Exception e) {
            Log.e(TAG,"image from bitmap failed");
            e.printStackTrace();
        }

        //start face detection
        Log.d(TAG,"face detection start");
        if(inputImage == null){
            Log.e(TAG,"face detection", "input image in null");
            return;
        }

        // High-accuracy landmark detection and face classification
        FaceDetectorOptions highAccuracyOpts =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                        .build();

        FaceDetector detector = FaceDetection.getClient(highAccuracyOpts);


        Log.d(TAG,"face detector created");


        try {
            detector.process(inputImage)
                    .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                        @Override
                        public void onSuccess(List<Face> faces) {
                            // Task completed successfully
                            if(listener!=null){
                                listener.onImageFacesDetected(1,bitmap,faces,key);
                            }

                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            // Task failed with an exception
                            Log.e(TAG,"face detection failed");
                        }
                    });

        }catch (Exception e){
            e.printStackTrace();
            Log.e(TAG," error while video face detection");
        }
        Log.d(TAG,"face detection end");
    }


    private JSONArray aFrameAllFaces2JsonArray(List<Face> faces){
        JSONArray allBounds = new JSONArray();

        for (Face face : faces) {
            Rect bound = face.getBoundingBox();

            JSONObject faceRes = new JSONObject();
            int face_top = bound.top;
            int face_bottom = bound.bottom;
            int face_left = bound.left;
            int face_right = bound.right;

            //exoportCroppedObject(imgFullPath, bound);

            try {
                faceRes.put("top", face_top);
                faceRes.put("bottom", face_bottom);
                faceRes.put("left", face_left);
                faceRes.put("right", face_right);

                allBounds.put(faceRes);
            }catch (Exception e){
                e.printStackTrace();
            }
        }
        return  allBounds;
    }


    public void exoportCroppedObject(String imageFilePath, Rect rect){

        try {
            String extraPart = "img_face_" + RandomNumberUtil.randomNumberBetween(2, 99999) + ".jpg";
            String output_path = imageFilePath + "_" + extraPart;
            ImageCropUtil.cropAndSave(imageFilePath, rect, output_path);
            ifh.copyFile(output_path, ExternalFileHandler.getPictureDirectory()+"/"+extraPart);
            ifh.deleteFile(output_path);
        }catch (Exception e){
            e.printStackTrace();
        }
    }


}
