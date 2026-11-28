package com.offlinew.ocsreening.compOCScreening;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import com.offlinew.ocsreening.Log.Log;
import com.offlinew.ocsreening.file.InternalFileHandler;

import java.util.ArrayList;
import java.util.List;

public class MatchingUX {
    private static String TAG = "MatchingUX";
    public interface finishedAnimation{
        void finished();
    }

    public static void playMatching(Context context, ImageView imgV, finishedAnimation listener){
        InternalFileHandler ifh = new InternalFileHandler(context);
        List<String> allFolders = ifh.getAllFiles(ifh.DIR_PROJECT,false);
        ArrayList<Bitmap> allImageFiles = new ArrayList<>();

        for(String folder: allFolders) {
            try {
                List<String> allFiles = ifh.getAllFiles(ifh.DIR_PROJECT + "/" + folder, false);
                for (String file : allFiles) {
                    Log.d(TAG, " File: " + file);
                    if (file.endsWith(".jpg") || file.endsWith(".png")) {

                        try {
                            String path = ifh.getInternalDirPath() +"/"+ ifh.DIR_PROJECT + "/" + folder + "/" + file;
                            Bitmap bitmap = BitmapFactory.decodeFile(path);
                            allImageFiles.add(bitmap);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }catch (Exception ignored){}
        }


        if(imgV==null){
            return;
        }

        MatchAnimator animator = new MatchAnimator();

        animator.start(
                imgV,
                allImageFiles,     // Put best match as last element
                3000,                 // 3 seconds
                15,                   // Very fast initially
                210,                  // Slow at end
                () -> {
                    // Animation finished
                    if(listener!= null){
                        listener.finished();
                    }
                }
        );




    }
}
