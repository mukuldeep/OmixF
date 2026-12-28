package com.offlinew.ocsreening.liveMatch;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.offlinew.ocsreening.Log.Log;
import com.offlinew.ocsreening.R;
import com.offlinew.ocsreening.oralC.OralCancerEngine;

import java.io.File;
import java.util.List;

public class LiveCamMeshActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION=41;
    private static final String TAG="LiveCamMeshActivity";
    private OralCaptureController controller;
    private TextView status;
    private TextView oralCancerResult;
    private PreviewView preview;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.widget.FrameLayout root=new android.widget.FrameLayout(this);
        preview = new PreviewView(this);
        preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        root.addView(preview,new android.widget.FrameLayout.LayoutParams(-1,-1));
        status = new TextView(this);
        status.setTextColor(android.graphics.Color.WHITE);
        status.setTextSize(18); status.setPadding(24,32,24,24);
        status.setBackgroundColor(0x99000000);

        oralCancerResult = new TextView(this);
        oralCancerResult.setTextColor(android.graphics.Color.WHITE);
        oralCancerResult.setTextSize(18); oralCancerResult.setPadding(24,32,24,24);
        oralCancerResult.setBackgroundColor(0x99000000);

        initializeOralEngine();

        android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-1,-2,
                android.view.Gravity.TOP);
        root.addView(status,lp);

        root.addView(oralCancerResult,lp);
        setContentView(root);

        if(ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)== PackageManager.PERMISSION_GRANTED)
            startCapture();
        else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION);
    }

    private void startCapture() {
        CaptureConfig cfg=new CaptureConfig.Builder()
                .setOpenRatioThreshold(0.18f)
                .setStableFramesRequired(8)
                .setShotCount(3)
                .setInterShotDelayMs(500)
                .build();
        controller=new OralCaptureController(this,this,preview,cfg,new OralCaptureCallback() {
            @Override public void onMouthMetrics(MouthMetrics m,int stable,boolean ready) {
                status.setText(!m.faceDetected?"Position your face in the frame":
                        String.format(java.util.Locale.US,"Mouth ratio: %.2f\n%s (%d/%d)",
                                m.openingRatio,ready?"Capturing":"Open your mouth wider",stable,8));
            }
            @Override public void onCaptureStarted(){status.setText("Mouth open — capturing images...");}
            @Override public void onCaptureCompleted(List<File> images) {
                status.setText("Captured "+images.size()+" images. Ready for TFLite.");
                Toast.makeText(LiveCamMeshActivity.this,"Saved "+images.size()+" oral images",Toast.LENGTH_SHORT).show();
                // Pass images to your pluggable TFLite inference component here.
                processBitmaps(images);
            }
            @Override public void onError(Throwable e) {
                status.setText("Capture error: "+e.getMessage());
            }
        });
        controller.start();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==CAMERA_PERMISSION && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startCapture();
        else { status.setText("Camera permission is required."); }
    }
    @Override protected void onDestroy(){
        if(controller!=null)
            controller.close();

        if (oralEngine != null) {
            oralEngine.close();
            oralEngine = null;
        }
        super.onDestroy();
    }

//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
//        setContentView(R.layout.activity_live_cam_mesh);
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });
//    }


    private void processBitmaps(List<File> images){
        for( File image: images){
            Bitmap bitmap = BitmapFactory.decodeFile(image.getAbsolutePath());
            detectOralCancer(bitmap);
        }
    }

    /**
     * OC SCREENING
     */

    private OralCancerEngine oralEngine;

    private void initializeOralEngine() {

        try {
            oralEngine = new OralCancerEngine(this);
            Log.d("ORAL", "Oral Cancer Engine Initialized");
        } catch (Exception e) {
            Log.e("ORAL", "Engine initialization failed", e.getMessage());
        }
    }


    private void detectOralCancer(Bitmap bitmap) {

        if ( oralEngine == null || bitmap == null) { //!isAdded() ||
            return;
        }

        oralEngine.classify(bitmap, new OralCancerEngine.Callback() {
                    @Override
                    public void onSuccess(OralCancerEngine.Prediction[] predictions) {
                        //if (!isAdded()) return;
                        runOnUiThread(() -> {
                            //if (!isAdded()) return;

                            if (predictions == null || predictions.length == 0) {
                                Log.d(TAG, "No prediction available");
                                return;
                            }

                            StringBuilder result = new StringBuilder();
                            for (OralCancerEngine.Prediction p : predictions) {
                                result.append(p.label).append(" : ").append(String.format(java.util.Locale.US, "%.2f%%", p.confidence * 100f)).append("\n");
                            }

                            OralCancerEngine.Prediction best = predictions[0];
                            result.append("\nTop prediction: ").append(best.label);
                            oralCancerResult.setText(result.toString());
                            Log.d(TAG, result.toString());
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {

                        //if (!isAdded()) return;

                        runOnUiThread(() -> {
                            //if (!isAdded()) return;
                            Log.d(TAG, "Analysis failed: " + e.getMessage());
                            Log.e("ORAL", "Classification failed"+ e.getMessage());
                        });
                    }
                }
        );
    }


//    @Override
//    public void onDestroyView() {
//
//        if (oralEngine != null) {
//            oralEngine.close();
//            oralEngine = null;
//        }
//
//        super.onDestroyView();
//    }

}