package com.offlinew.ocsreening;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.offlinew.ocsreening.Log.Log;

import com.offlinew.ocsreening.compOCScreening.OCScreenFragment;
import com.offlinew.ocsreening.db.DBinitializer;
import com.offlinew.ocsreening.face.FaceDatabase;
import com.offlinew.ocsreening.file.InternalFileHandler;
import com.offlinew.ocsreening.liveMatch.LiveCamMeshActivity;
import com.offlinew.ocsreening.utils.FileDownloader;
import com.offlinew.ocsreening.utils.InternetUtil;
import com.offlinew.ocsreening.utils.RandomNumberUtil;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static String TAG = "UnifiedActivity";


    InternalFileHandler ifh;
    Context context;
    FrameLayout uAFragmentContainer;
    Fragment selectedFragment = null, celebMatchFragment = null;
    CardView celebNavBtn, liveScanNavBtn;


    FaceDatabase database;

    private static final int PICK_IMAGE = 12981;


    RelativeLayout overlayMsgHolder;
    TextView overlayMsgText;





    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        initX();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            init(v);
            return insets;
        });
    }


    private void initX(){
        context = this;
        new DBinitializer(context);
        database = new FaceDatabase(context);

        ifh = new InternalFileHandler(context);
        ifh.createRequiredSubDirectory();
        //todo comment before publish
        ifh.printInternalDirectoryTree();

        Log.d(TAG, "started now");

        //downloadFaceVectors();
    }

    private void init(View v){

        uAFragmentContainer = findViewById(R.id.unifiedFragmentContainer);

        celebNavBtn = findViewById(R.id.nav_top_celeb_btn);
        liveScanNavBtn = findViewById(R.id.nav_live_scan_btn);

        overlayMsgHolder = findViewById(R.id.overlay_msg_holder);
        overlayMsgText = findViewById(R.id.overlay_msg_text);


        handle_nav_btn_click();

        show_fragment(OCScreenFragment.fragmentId);

        checkInternet();

    }



    private void handle_nav_btn_click(){
        celebNavBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                //show_fragment(CelebMatchFragment.fragmentId);
                Intent intent = new Intent(MainActivity.this, AdminActivity.class);
                //intent.putExtra("USER_KEY", "Hello from MainActivity!");
                startActivity(intent);
            }
        });

        liveScanNavBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                //show_fragment(CelebMatchFragment.fragmentId);
                Intent intent = new Intent(MainActivity.this, LiveCamMeshActivity.class);
                //intent.putExtra("USER_KEY", "Hello from MainActivity!");
                startActivity(intent);
            }
        });

        overlayMsgHolder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                overlayMsgHolder.setVisibility(GONE);
                overlayMsgText.setText("");
            }
        });
    }

    private void checkInternet(){
        if(!InternetUtil.isInternetAvailable(context)) {
            showOverlayMessage(context.getString(R.string.no_internet_available));
        }
    }
    private void showOverlayMessage(String msg){
        overlayMsgText.setText(msg);
        overlayMsgHolder.setVisibility(VISIBLE);
    }

    private void show_fragment(int fragmentId){

        if(fragmentId == OCScreenFragment.fragmentId) {
            if(celebMatchFragment == null){
                celebMatchFragment = new OCScreenFragment();
            }
            selectedFragment = celebMatchFragment;
        }


        if (selectedFragment != null) {
            //getSupportFragmentManager().popBackStackImmediate();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.unifiedFragmentContainer, selectedFragment)
                    .commit();
        }

    }

    /**
     * COMP - celeb matching
     */

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();


        }
    }



//    private void exportFromDB(){
//        JSONObject jo = new JSONObject();
//        List<FaceData> faces = database.getAllFaces();
//        for (FaceData face : faces) {
//            try {
//                jo.put(face.name, new JSONArray(face.embedding));
//            } catch (JSONException e) {
//                e.printStackTrace();
//            }
//        }
//
//        String filename = "export_"+ TimeUtil.getTimeStampMillis() +".json";
//        ifh.writeToFile(ifh.DIR_OTHERS, filename,jo.toString());
//        ifh.copyFile(ifh.getInternalDirPath()+"/"+ifh.DIR_OTHERS+"/"+filename, ExternalFileHandler.getPictureDirectory()+"/"+filename+".svg");
//    }






//    private void saveFace(float[] embedding){
//        String name = ((EditText) findViewById(R.id.inputName)).getText().toString();
//        if(!name.isEmpty()){
//            database.insertFace(name, embedding);
//        }
//    }



    private void processFaceVectors(){
        String metaStr = ifh.readFromTextFile(ifh.DIR_PROJECT,"meta.json");
        String metaFolderPath = "https://.........";
        try {
            JSONArray metas = new JSONArray(metaStr);
            for(int i=0; i<metas.length();i++){
                JSONObject meta = metas.getJSONObject(i);

                String filename = meta.getString("file");
                long filesize = meta.getLong("size");
                String localPath = ifh.getInternalDirPath()+"/"+ifh.DIR_PROJECT+"/"+filename;
                if(!ifh.isExists(ifh.DIR_PROJECT,filename)){
                    File downloadedFile = new File(localPath);
                    FileDownloader.download(metaFolderPath+filename, downloadedFile, new FileDownloader.DownloadListener() {
                        @Override
                        public void onProgress(int percent) {
                            Log.d("FILE DOWNLOADER: "," "+percent+"%");
                        }

                        @Override
                        public void onSuccess(File file) {
                            Log.d("FILE DOWNLOADER: "," downloaded!");
                            if(filesize == file.length()){
                                Log.d("FILE DOWNLOADER: "," downloaded file size matched");
                                processFaceVector(file.getName());
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            e.printStackTrace();
                        }
                    });


                    break;
                }

            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    private void processFaceVector(String filename){
        try{
            String faceVectors = ifh.readFromTextFile(ifh.DIR_PROJECT,filename);
            JSONObject fvJO = new JSONObject(faceVectors);
            for (Iterator<String> it = fvJO.keys(); it.hasNext(); ) {
                String faceFileName = it.next();
                JSONArray fv = fvJO.getJSONArray(faceFileName);

                Log.d("FV Arr ja",fv.toString());

                float[] floatArray = new float[fv.length()];
                for (int i = 0; i < floatArray.length; i++) floatArray[i] = (float) fv.optDouble(i, 0.0);

                saveFace(faceFileName,floatArray);

            }

        }catch (Exception e){
            e.printStackTrace();
        }

        //processFaceVectors();
    }

    private void saveFace(String name, float[] embedding){
        if(!name.isEmpty()){
            Log.d("saveFace","saving 2 db for "+name);
            database.insertFace(name, embedding);
        }
    }
}