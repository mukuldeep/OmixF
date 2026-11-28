package com.offlinew.ocsreening.faceDetection;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;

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
import com.offlinew.ocsreening.utils.IntX;
import com.offlinew.ocsreening.utils.RandomNumberUtil;


import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VideoFaceDetector {

    private static String TAG = "VideoFaceDetector";
    Context context;
    InternalFileHandler ifh;
    OnVideoFaceDetectorListener listener;
    JSONObject resSoFar;

    //FaceDataDB faceDataDB;

    public interface OnVideoFaceDetectorListener {
        void onVideoFaceDetectionComplete(int statusCode,String videoFileName,String result);
    }

    public interface OnImageFacesDetectorListener {
        void onImageFacesDetected(int statusCode,List<Face> faces);
    }

    public VideoFaceDetector(Context context, OnVideoFaceDetectorListener listener){
        this.context = context;
        this.listener = listener;
        ifh = new InternalFileHandler(context);
        resSoFar = new JSONObject();
        //faceDataDB = new FaceDataDB(context);
    }

    /**
     * detects video faces asynchronously
     * @param video_file_name filename for the video to be processed, all frames should be saved before
     * @return
     */
    public void video_face_detection_async(String video_file_name){
        String video_frame_folder = ifh.getInternalDirPath()+"/"+ifh.DIR_VIDEO_TEMP+"/"+video_file_name+"_frames";
        List<String> allFramePaths = ifh.getAllFiles(ifh.DIR_VIDEO_TEMP+"/"+video_file_name+"_frames",false);

        Log.d(TAG,"all frame files size : "+allFramePaths.size());
        if(allFramePaths.size()==0){
            return;
        }

        //sort frames based on number in file name
        allFramePaths.sort(Comparator.comparingInt(s -> {
            Matcher m = Pattern.compile("\\d+").matcher(s);
            return m.find() ? Integer.parseInt(m.group()) : 0;
        }));
        Log.d(TAG,"allFramePaths: "+allFramePaths);

        process_all_frames_one_by_one_asynchronously(allFramePaths, 0,video_file_name);

    }

    private void process_all_frames_one_by_one_asynchronously(List<String> allFramePaths, int position, String videoFileName){
        Log.d(TAG,"processing "+position+"/"+allFramePaths.size()+" frame");
        if(resSoFar == null){
            resSoFar = new JSONObject();
        }

        //breaking condition
        if(position >= allFramePaths.size()){
            try {
                resSoFar.put("fps", "8" );//+ VideoFragment.fps);
            }catch (Exception e){
                e.printStackTrace();
            }
            if (listener != null) {
                listener.onVideoFaceDetectionComplete(3,videoFileName,resSoFar.toString());
            }

            //faceDataDB.saveFaceData(videoFileName,resSoFar.toString());
            return;
        }

        //prepare input image
        String img_full_path = ifh.getInternalDirPath()+"/"+ifh.DIR_VIDEO_TEMP+"/"+videoFileName+"_frames/"+allFramePaths.get(position);
        Log.d(TAG,"framepath: "+img_full_path);
        InputImage inputImage = null;
        try {
            Uri uri = Uri.fromFile(new File(img_full_path)); // CORRECT way
            inputImage = InputImage.fromFilePath(context, uri);
        } catch (Exception e) {
            Log.e(TAG,"image from uri failed");
            e.printStackTrace();
        }

        //start face detection
        Log.d(TAG,"face detection start");
        if(inputImage == null){
            Log.e(TAG,"face detection", "input image in null");
            //todo may start process for next frame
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
            //Task<List<Face>> result =
                    detector.process(inputImage)
                            .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                                        @Override
                                        public void onSuccess(List<Face> faces) {
                                            // Task completed successfully
                                            try {
                                                JSONArray facesArr = aFrameAllFaces2JsonArray(faces);

                                                int frameNo = IntX.extractNumber(allFramePaths.get(position));
                                                if(frameNo != -1) {
                                                    resSoFar.put(""+frameNo, facesArr);
                                                }
                                                Log.d(TAG,"faces:"+facesArr);
                                            }catch (Exception e){
                                                e.printStackTrace();
                                            }
                                            process_all_frames_one_by_one_asynchronously(allFramePaths, position+1 ,videoFileName);
                                            // ...
                                        }
                                    })
                            .addOnFailureListener(new OnFailureListener() {
                                        @Override
                                        public void onFailure(@NonNull Exception e) {
                                            // Task failed with an exception
                                            // ...
                                            Log.e(TAG,"face detection failed");
                                            process_all_frames_one_by_one_asynchronously(allFramePaths, position+1 ,videoFileName);
                                        }
                                    });

        }catch (Exception e){
            e.printStackTrace();
            Log.e(TAG," error while video face detection");
        }
        Log.d(TAG,"face detection end");

    }




    private void detectFacesAsync(Bitmap bitmap){

        //Log.d(TAG,"image path: "+img_full_path);
        InputImage inputImage = null;
        try {
            //Uri uri = Uri.fromFile(new File(img_full_path)); // CORRECT way
            //inputImage = InputImage.fromFilePath(context, uri);
            inputImage = InputImage.fromBitmap(bitmap,0);
        } catch (Exception e) {
            Log.e(TAG,"image from uri failed");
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
            //Task<List<Face>> result =
            detector.process(inputImage)
                    .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                        @Override
                        public void onSuccess(List<Face> faces) {
                            // Task completed successfully
                            try {
                                JSONArray facesArr = aFrameAllFaces2JsonArray(faces);

                                Log.d(TAG,"faces:"+facesArr);
                            }catch (Exception e){
                                e.printStackTrace();
                            }

                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            // Task failed with an exception
                            // ...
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
