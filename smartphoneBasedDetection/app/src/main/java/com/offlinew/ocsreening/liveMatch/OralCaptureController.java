package com.offlinew.ocsreening.liveMatch;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.facemesh.FaceMeshDetection;
import com.google.mlkit.vision.facemesh.FaceMeshDetector;
import com.google.mlkit.vision.facemesh.FaceMeshDetectorOptions;
//import com.google.mlkit.vision.face.mesh.FaceMesh;
//import com.google.mlkit.vision.face.mesh.FaceMeshDetection;
//import com.google.mlkit.vision.face.mesh.FaceMeshDetector;
//import com.google.mlkit.vision.face.mesh.FaceMeshDetectorOptions;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lifecycle-bound CameraX + ML Kit orchestration.
 * Uses a single in-flight ML Kit task and always closes ImageProxy.
 */
public final class OralCaptureController {
    private final Context appContext;
    private final LifecycleOwner lifecycleOwner;
    private final PreviewView previewView;
    private final CaptureConfig config;
    private final OralCaptureCallback callback;
    private final ExecutorService analysisExecutor=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final AtomicBoolean processing=new AtomicBoolean(false);
    private final MouthOpennessAnalyzer mouthAnalyzer=new MouthOpennessAnalyzer();
    private final List<File> captured=new ArrayList<>();
    private FaceMeshDetector detector;
    private ImageCapture imageCapture;
    private int stableFrames=0, shotsRemaining=0;
    private boolean capturing=false, released=false;
    private long lastCaptureAt=0;

    public OralCaptureController(Context context, LifecycleOwner owner, PreviewView preview,
            CaptureConfig config, OralCaptureCallback callback) {
        this.appContext=context.getApplicationContext(); this.lifecycleOwner=owner;
        this.previewView=preview; this.config=config; this.callback=callback;
    }

    public void start() {
        FaceMeshDetectorOptions options=new FaceMeshDetectorOptions.Builder()
                .setUseCase(FaceMeshDetectorOptions.FACE_MESH).build();
        detector= FaceMeshDetection.getClient(options);
        ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(appContext);
        future.addListener(() -> {
            try { bindCamera(future.get()); }
            catch(Exception e){ postError(e); }
        }, ContextCompat.getMainExecutor(appContext));
    }

    private void bindCamera(ProcessCameraProvider provider) {
        if(released) return;
        Preview preview=new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        imageCapture=new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build();
        ImageAnalysis analysis=new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        analysis.setAnalyzer(analysisExecutor, this::analyzeFrame);
        provider.unbindAll();
        // Oral cavity imaging normally benefits from the FRONT camera for self-positioning.
        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA,
                preview, analysis, imageCapture);
    }

    private void analyzeFrame(ImageProxy proxy) {
        if(released || detector==null || !processing.compareAndSet(false,true)) {
            proxy.close(); return;
        }
        if(proxy.getImage()==null) { processing.set(false); proxy.close(); return; }
        InputImage input=InputImage.fromMediaImage(proxy.getImage(), proxy.getImageInfo().getRotationDegrees());
        detector.process(input)
            .addOnSuccessListener(analysisExecutor, meshes -> {
                MouthMetrics metrics=meshes.isEmpty()?MouthMetrics.noFace():mouthAnalyzer.analyze(meshes.get(0));
                if(metrics.isOpen(config.openRatioThreshold)) stableFrames++;
                else stableFrames=0;
                boolean ready=stableFrames>=config.stableFramesRequired;
                main.post(() -> {
                    if(!released) callback.onMouthMetrics(metrics, stableFrames, ready);
                });
                if(ready && !capturing && System.currentTimeMillis()-lastCaptureAt>=config.captureCooldownMs) {
                    main.post(this::beginBurst);
                }
            })
            .addOnFailureListener(analysisExecutor, this::postError)
            .addOnCompleteListener(analysisExecutor, task -> {
                processing.set(false);
                proxy.close();
            });
    }

    private void beginBurst() {
        if(released || capturing || imageCapture==null) return;
        capturing=true; shotsRemaining=config.shotCount; captured.clear(); stableFrames=0;
        callback.onCaptureStarted(); takeNextShot();
    }

    private void takeNextShot() {
        if(released) return;
        File base=appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
        if(base==null){finishBurst(new IllegalStateException("App-specific picture storage unavailable"));return;}
        File dir=new File(base,"oral-capture");
        if(!dir.exists() && !dir.mkdirs()){finishBurst(new IllegalStateException("Cannot create capture directory"));return;}
        String stamp=new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        File out=new File(dir,"oral_"+stamp+".jpg");
        ImageCapture.OutputFileOptions opts=new ImageCapture.OutputFileOptions.Builder(out).build();
        imageCapture.takePicture(opts, ContextCompat.getMainExecutor(appContext),
            new ImageCapture.OnImageSavedCallback() {
                @Override public void onImageSaved(ImageCapture.OutputFileResults result) {
                    captured.add(out); shotsRemaining--;
                    if(shotsRemaining>0) main.postDelayed(OralCaptureController.this::takeNextShot, config.interShotDelayMs);
                    else finishBurst(null);
                }
                @Override public void onError(ImageCaptureException ex) { finishBurst(ex); }
            });
    }

    private void finishBurst(Throwable error) {
        capturing=false; lastCaptureAt=System.currentTimeMillis();
        if(error!=null) callback.onError(error);
        else callback.onCaptureCompleted(new ArrayList<>(captured));
    }
    private void postError(Throwable t){ main.post(() -> {if(!released) callback.onError(t);}); }

    /** Call from Activity/Fragment onDestroy or when leaving capture screen. */
    public void close() {
        released=true;
        main.removeCallbacksAndMessages(null);
        if(detector!=null) detector.close();
        analysisExecutor.shutdown();
    }
}
