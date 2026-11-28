package com.offlinew.ocsreening;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.offlinew.ocsreening.Log.Log;
import com.offlinew.ocsreening.adminSp.FileTraversalUtil;
import com.offlinew.ocsreening.face.FaceDatabase;
import com.offlinew.ocsreening.face.FaceEngine;
import com.offlinew.ocsreening.file.ExternalFileHandler;
import com.offlinew.ocsreening.file.InternalFileHandler;
import com.offlinew.ocsreening.utils.TimeUtil;
import com.offlinew.ocsreening.utils.ZipUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

public class AdminActivity extends AppCompatActivity {
    private static String TAG = "AdminActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            init(v);
            return insets;
        });
    }

    FaceEngine engine;
    FaceDatabase database;

    private static final int PICK_ZIP_REQUEST = 84501;
    InternalFileHandler ifh;

    ArrayList<String> allFiles = new ArrayList<>();

    HashMap<String, float[]> faceVectorsMap;
    int processIndex = 0;


    private void init(View v){
        ifh = new InternalFileHandler(this);
        ifh.printInternalDirectoryTree();
        faceVectorsMap = new HashMap<>();

        findViewById(R.id.selectZipBtn).setOnClickListener(btn -> {
            selectZipFile();
        });

        findViewById(R.id.processBtn).setOnClickListener(btn -> {
            startProcess();
        });

        try {
            engine = new FaceEngine(this);
        }catch (Exception e){
            e.printStackTrace();
        }
        database = new FaceDatabase(this);

    }

    private void startProcess(){



        FileTraversalUtil.traverse("", new File(ifh.getInternalDirPath() + "/" + ifh.DIR_OTHERS+"/photos/"), new FileTraversalUtil.FileVisitor() {
            @Override
            public void onFile(String relFolder, File file) {
                allFiles.add(relFolder+"/"+file.getName());
            }

            @Override
            public void onDirectory(File dir) {

            }
        });

        processOneByOne();

//        for(String f: allFiles){
//            Log.d(TAG,"File:"+f);
//            try {
//                if(isImageFileValid(ifh.getInternalDirPath() + "/" + ifh.DIR_OTHERS + "/" + f)) {
//                    Bitmap bitmap = BitmapFactory.decodeFile(ifh.getInternalDirPath() + "/" + ifh.DIR_OTHERS + "/" + f);
//                    face2vector(f, bitmap);
//                }else{
//                    Log.e(TAG,"INVALID IMAGE!!");
//                }
//            }catch (Exception e){
//                e.printStackTrace();
//            }
//        }
    }

    private void processOneByOne(){
        processIndex++;
        if(processIndex >= allFiles.size()){
            Log.d("FACE VECTORIZATION","COMPLETE ####");
            exportFaceVectorMap();
            return;
        }
        String f = allFiles.get(processIndex);
        Log.d(TAG,"File:"+f+ " ("+processIndex+"/"+allFiles.size()+")");
        try {
            //if(isImageFileValid(ifh.getInternalDirPath() + "/" + ifh.DIR_OTHERS  + f)) {
                Bitmap bitmap = BitmapFactory.decodeFile(ifh.getInternalDirPath() + "/" + ifh.DIR_OTHERS + "/" + f);
                face2vector(f, bitmap);
            //}else{
            //    Log.e(TAG,"INVALID IMAGE!!");
            //    processOneByOne();
            //}
        }catch (Exception e){
            e.printStackTrace();
            processOneByOne();
        }
    }

    private void face2vector(String name ,Bitmap bitmap) {

        engine.getFaceEmbedding(bitmap,
                new FaceEngine.Callback() {

                    @Override
                    public void onSuccess(float[] embedding) {
                        saveFace(name,embedding);
                        processOneByOne();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        e.printStackTrace();
                        processOneByOne();
                    }
                });
    }

    public static boolean isImageFileValid(String path) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;

        BitmapFactory.decodeFile(path, options);

        return options.outWidth > 0 && options.outHeight > 0;
    }

    private void saveFace(String name, float[] embedding){
        if(!name.isEmpty()){
            database.insertFace(name, embedding);

            faceVectorsMap.put(name, embedding);
            Log.d(TAG,"saved embedding for "+name);
        }
    }

    private void exportFaceVectorMap(){
        Log.d(TAG,"### Exporting...faces:"+faceVectorsMap.size());
        JSONObject jo = new JSONObject();
        for(String k: faceVectorsMap.keySet()){
            try {

                JSONArray array = new JSONArray();
                float[] fv = faceVectorsMap.get(k);
                for (float v : fv) {
                    array.put(v);
                }

                jo.put(k,array);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        String filename = "export_"+ TimeUtil.getTimeStampMillis() +".json";
        ifh.writeToFile(ifh.DIR_OTHERS, filename,jo.toString());
        ifh.copyFile(ifh.getInternalDirPath()+"/"+ifh.DIR_OTHERS+"/"+filename, ExternalFileHandler.getPictureDirectory()+"/"+filename+".svg");
    }

    public void selectZipFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/zip");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_ZIP_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_ZIP_REQUEST && resultCode == RESULT_OK) {
            if (data != null) {
                Uri uri = data.getData();

                try {
                    ZipUtil.unzip(this,uri,ifh.getInternalDirPath()+"/"+ifh.DIR_OTHERS);
                    Log.d(TAG,"unzipped! ");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}