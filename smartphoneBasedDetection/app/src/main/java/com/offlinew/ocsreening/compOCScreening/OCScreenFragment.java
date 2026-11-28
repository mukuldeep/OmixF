package com.offlinew.ocsreening.compOCScreening;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.face.Face;
import com.offlinew.ocsreening.Log.Log;
import com.offlinew.ocsreening.R;
import com.offlinew.ocsreening.face.FaceCropUtils;
import com.offlinew.ocsreening.face.FaceData;
import com.offlinew.ocsreening.face.FaceDatabase;
import com.offlinew.ocsreening.face.FaceEngine;
import com.offlinew.ocsreening.face.FaceMatcher;
import com.offlinew.ocsreening.face.PercentStreatch;
import com.offlinew.ocsreening.faceDetection.ImageFacesDetector;
import com.offlinew.ocsreening.file.InternalFileHandler;
import com.offlinew.ocsreening.image.ImageCropUtil;
import com.offlinew.ocsreening.oralC.OralCancerEngine;
import com.offlinew.ocsreening.utils.FileDownloader;
import com.offlinew.ocsreening.utils.InstallInfoUtil;
import com.offlinew.ocsreening.utils.ScreenShotUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link OCScreenFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class OCScreenFragment extends Fragment {

    public static final int fragmentId = 9237;
    public static final String TAG = "OCScreenFragment";


    FaceEngine engine;
    FaceDatabase database;
    InternalFileHandler ifh;

    //LinearLayout matchHolderLinLay;

    Context context;

    ImageView selfPhoto, celebPhoto, oCScreenCloseBtn;
    TextView celebName, celebPercentage;

    CardView selectBtn, oCScreenCard;
    ProgressBar celebProgress;
    RelativeLayout faceChooserHolder, oCScreenRel, celebProgressV2;
    LinearLayout faceChooserLin;

    //rotate
    CardView oCScreenPhotoRotateHolder;
    ImageView oCScreenRotatePhoto;
    ImageButton oCScreenPhotoRotateBtn,oCScreenPhotoRotateDoneBtn;

    String res_percent = "";
    String res_name = "";

    private ActivityResultLauncher<Intent> imagePickerLauncher;

    ImageFacesDetector imageFacesDetector;

    Bitmap selfPhotoBitmap, celebPhotoBitmap, selectedBitmap;
    float[] selfPhotoEmbedding;

    // 1. Create a background thread executor and a UI handler
    ExecutorService executor = Executors.newSingleThreadExecutor();
    Handler mainHandler = new Handler(Looper.getMainLooper());

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public OCScreenFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment OCScreenFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static OCScreenFragment newInstance(String param1, String param2) {
        OCScreenFragment fragment = new OCScreenFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }

        initializeOralEngine();

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View v =  inflater.inflate(R.layout.fragment_celeb_match, container, false);

        init(v);

        return v;
    }

    @Override
    public void onDestroyView() {

        if (oralEngine != null) {
            oralEngine.close();
            oralEngine = null;
        }

        super.onDestroyView();
    }



    private void init(View v){
        context = v.getContext();
        ifh = new InternalFileHandler(context);
        ifh.createRequiredSubDirectory();
        try {
            engine = new FaceEngine(context);
        }catch (Exception e){
            e.printStackTrace();
        }
        database = new FaceDatabase(context);

        selectBtn = v.findViewById(R.id.oCScreenSelectPhotoBtn);
        celebProgress = v.findViewById(R.id.celebProgress);
        celebProgressV2 = v.findViewById(R.id.celebProgressV2);
        oCScreenCard = v.findViewById(R.id.oCScreenCard);
        oCScreenRel = v.findViewById(R.id.oCScreenRel);

        oCScreenPhotoRotateHolder = v.findViewById(R.id.oCScreenPhotoRotateHolder);
        oCScreenRotatePhoto = v.findViewById(R.id.oCScreenRotatePhoto);
        oCScreenPhotoRotateBtn = v.findViewById(R.id.oCScreenRotatePhotoBtn);
        oCScreenPhotoRotateDoneBtn = v.findViewById(R.id.oCScreenRotatePhotoDoneBtn);

        selfPhoto = v.findViewById(R.id.oCScreenPhotoOwn);
        celebPhoto = v.findViewById(R.id.oCScreenPhotoCeleb);
        celebName = v.findViewById(R.id.oCScreenCelebName);
        celebPercentage = v.findViewById(R.id.oCScreenCelebPercent);

        faceChooserHolder = v.findViewById(R.id.faceChooserOuter);
        faceChooserLin = v.findViewById(R.id.faceChooserLinList);
        oCScreenCloseBtn = v.findViewById(R.id.oCScreenCloseBtn);

        //matchHolderLinLay = v.findViewById(R.id.matchHolderLinLay);

        (v.findViewById(R.id.oCScreenSelectPhotoBtn)).setOnClickListener(btn -> {
                openImagePicker();
        });
        (v.findViewById(R.id.oCScreenCloseBtn)).setOnClickListener(btn -> {
            resetOCScreen();
        });

        (v.findViewById(R.id.oCScreenShareBtn)).setOnClickListener(btn -> {
            screenShotAndShare();
        });

        setupImageFaceDetector();
        setupImagePicker();

        setupSelectionRotator();

//        ((Button) v.findViewById(R.id.adminBtn)).setOnClickListener(btn -> {
//            Intent intent = new Intent(MainActivity.this, AdminActivity.class);
//            startActivity(intent);
//        });

//        ((Button) v.findViewById(R.id.exportBtn)).setOnClickListener(btn -> {
//            exportFromDB();
//        });

        //downloadFaceVectors();
        hideAll();
        selectBtn.setVisibility(VISIBLE);

    }

    /**
     * UI SECTION
     */

    private void hideAll(){
        oCScreenCard.setVisibility(GONE);
        celebProgress.setVisibility(GONE);
        celebProgressV2.setVisibility(GONE);
        selectBtn.setVisibility(GONE);
        faceChooserHolder.setVisibility(GONE);
        oCScreenPhotoRotateHolder.setVisibility(GONE);
    }

    /**
     * OC SCREENING
     */

    private OralCancerEngine oralEngine;

    private void initializeOralEngine() {

        try {
            oralEngine = new OralCancerEngine(getContext());
            Log.d("ORAL", "Oral Cancer Engine Initialized");

        } catch (Exception e) {
            Log.e("ORAL", "Engine initialization failed", e.getMessage());
        }
    }


    private void detectOralCancer(Bitmap bitmap) {

        if (!isAdded() || oralEngine == null || bitmap == null) {
            return;
        }

        oralEngine.classify(
                bitmap,
                new OralCancerEngine.Callback() {

                    @Override
                    public void onSuccess(
                            OralCancerEngine.Prediction[] predictions) {

                        if (!isAdded()) return;

                        requireActivity().runOnUiThread(() -> {

                            if (!isAdded()) return;

                            if (predictions == null ||
                                    predictions.length == 0) {
                                Log.d(TAG, "No prediction available");
                                return;
                            }

                            StringBuilder result =
                                    new StringBuilder();

                            for (OralCancerEngine.Prediction p :
                                    predictions) {

                                result.append(p.label)
                                        .append(" : ")
                                        .append(String.format(
                                                java.util.Locale.US,
                                                "%.2f%%",
                                                p.confidence * 100f
                                        ))
                                        .append("\n");
                            }

                            OralCancerEngine.Prediction best = predictions[0];

                            result.append("\nTop prediction: ")
                                    .append(best.label);

                            celebName.setText(result.toString());

                            Log.d(TAG, result.toString());
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {

                        if (!isAdded()) return;

                        requireActivity().runOnUiThread(() -> {
                            if (!isAdded()) return;
                            Log.d(TAG, "Analysis failed: " + e.getMessage());
                            Log.e("ORAL", "Classification failed"+ e.getMessage());
                        });
                    }
                }
        );
    }


    /**
     * FACE MATCH SECTION
     */

    private void resetOCScreen(){
        hideAll();
        selectBtn.setVisibility(VISIBLE);
        selfPhoto.setImageResource(R.drawable.just_grey_eee);
        celebPhoto.setImageResource(R.drawable.just_grey_eee);
        celebName.setText("");
        celebPercentage.setText("");
        res_name = "";
        res_percent = "";
    }


    private void searchFace(Bitmap bitmap) {
        //celebProgress.setVisibility(VISIBLE);
        celebProgressV2.setVisibility(VISIBLE);


        engine.getFaceEmbedding(bitmap, new FaceEngine.Callback() {

            @Override
            public void onSuccess(float[] embedding) {

                selfPhotoEmbedding = embedding;
                showMatchedImages(embedding);

//                        FaceMatcher.Result result = FaceMatcher.findBestMatch(embedding,database.getAllFaces());
//                        TextView textView = findViewById(R.id.text);
//                        ImageView imageView = findViewById(R.id.photoMatch);
//
//                        if (result != null && result.similarity > 0.25f) {
//                            Log.d("FACE", "Matched: " + result.face.name + " score=" + result.similarity);
//                            textView.setText("Matched: " + result.face.name + " score=" + result.similarity);
//
//                            try {
//                                Bitmap bitmap = BitmapFactory.decodeFile(ifh.getInternalDirPath()+"/"+ifh.DIR_OTHERS+result.face.name);
//                                imageView.setImageBitmap(bitmap);
//                            }catch (Exception ignored){}
//
//                        } else {
//                            textView.setText("Unknown face");
//                            Log.d("FACE", "Unknown face");
//                        }
//
//                        saveFace(embedding);
            }

            @Override
            public void onFailure(Exception e) {
                celebProgress.setVisibility(GONE);
                celebProgressV2.setVisibility(GONE);
                e.printStackTrace();
            }
        });
    }

    private void showMatchedImages(float[] embedding){

        // 2. Run the background task
        executor.execute(() -> {
            // Heavy calculation runs here
            //matchHolderLinLay.removeAllViews();
            List<FaceMatcher.Result> results = FaceMatcher.findTopMatchesPQ(embedding,database.getAllFaces(), 3);

            // 3. Post the results back to the UI thread
            mainHandler.post(() -> {
                if(results==null || results.isEmpty()){
                    Toast.makeText(context,context.getString(R.string.face_not_matched_well_enough), Toast.LENGTH_SHORT).show();
                    celebProgress.setVisibility(GONE);
                    celebProgressV2.setVisibility(GONE);
                    return;
                }

                int matchIndex = 0;//RandomNumberUtil.randomNumberBetween(0,results.size());
                showMatchedImage(results.get(matchIndex));
        //        for(FaceMatcher.Result result : results){
        //            showMatchedImage(result);
        //            break;
        //        }
            });
        });

    }
    private void showMatchedImage(FaceMatcher.Result result){
        if (result != null && result.similarity > 0.25f) {
//            View matchCard = LayoutInflater.from(this).inflate(R.layout.match_card_layout,matchHolderLinLay, false);
//            TextView nameText = matchCard.findViewById(R.id.awardCardText);
//            TextView percentText = matchCard.findViewById(R.id.awardCardNumber);
//            ImageView matchImage = matchCard.findViewById(R.id.awardCardLogo);

            Log.d("FACE", "Matched: " + result.face.name + " score=" + result.similarity);
            //nameText.setText(result.face.name);

            float percentMatch = result.similarity * 100f;
            percentMatch = PercentStreatch.stretchPercentage(percentMatch);

            celebPercentage.setText(" "+((int)percentMatch)+"% match");
            res_percent = " "+((int)percentMatch)+"% "+context.getString(R.string.matched);

            //String name = getImageFile(result.face.name,celebPhoto);
            //celebName.setText(name);
            //res_name = name;
//            try {
//                Bitmap bitmap = BitmapFactory.decodeFile(ifh.getInternalDirPath()+"/"+ifh.DIR_OTHERS+result.face.name);
//                matchImage.setImageBitmap(bitmap);
//            }catch (Exception ignored){}

//            matchHolderLinLay.addView(matchCard);

        } else {
            Log.d("FACE", "Unknown face");
            Toast.makeText(context,context.getString(R.string.face_not_matched_well_enough), Toast.LENGTH_SHORT).show();
            celebProgress.setVisibility(GONE);
            celebProgressV2.setVisibility(GONE);
        }
    }


    private void loadImageToView(String path, ImageView imgView){

        MatchingUX.playMatching(getContext(), celebPhoto, new MatchingUX.finishedAnimation() {
            @Override
            public void finished() {

                try {
                    Bitmap bitmap = BitmapFactory.decodeFile(path);
                    imgView.setImageBitmap(bitmap);
                    celebName.setText(res_name);

                }catch (Exception e){
                    e.printStackTrace();
                }
            }
        });
    }

    private void loadImageToView(Bitmap bitmap, ImageView imgView){

        try {

            MatchingUX.playMatching(getContext(), celebPhoto, new MatchingUX.finishedAnimation() {
                @Override
                public void finished() {
                    try {
                        //Bitmap bitmap = BitmapFactory.decodeFile(path);
                        imgView.setImageBitmap(bitmap);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    /**
     * Image face detector section
     */
    private void setupImageFaceDetector(){
        imageFacesDetector = new ImageFacesDetector(context, new ImageFacesDetector.OnImageFacesDetectorListener() {
            @Override
            public void onImageFacesDetected(int statusCode,Bitmap bitmapX, List<Face> faces, String key) {
                Bitmap bitmap = bitmapX.copy(bitmapX.getConfig(),true);


                if(key.equals("selectedImage")) {
                    if (faces.size() == 0) {
                        Toast.makeText(context, context.getString(R.string.no_face_found), Toast.LENGTH_SHORT).show();
                        selfPhoto.setImageBitmap(bitmap);
                    } else if (faces.size() == 1) {
                        Rect potraitBoundingBox = FaceCropUtils.getPortraitBoundingBox(bitmap, faces.get(0).getBoundingBox(),2.2f);
                        Bitmap faceBitmap = ImageCropUtil.cropImage(bitmap, potraitBoundingBox);
                        selfPhoto.setImageBitmap(faceBitmap);
                        selfPhotoBitmap = faceBitmap.copy(faceBitmap.getConfig(), true);
                        //searchFace(faceBitmap);
                        //todo oc
                        detectOralCancer(faceBitmap);
                    } else {
                        Toast.makeText(context, context.getString(R.string.multiple_faces_found), Toast.LENGTH_SHORT).show();
                        openFaceChooser(bitmap, faces);
//                    Rect potraitBoundingBox = FaceCropUtils.getPortraitBoundingBox(bitmap,faces.get(0).getBoundingBox());
//                    Bitmap faceBitmap = ImageCropUtil.cropImage(bitmap, potraitBoundingBox);
//                    selfPhoto.setImageBitmap(faceBitmap);
//                    searchFace(faceBitmap);
                    }
                }else if(key.equals("afterDownload")){

                    try {
                        Log.d(TAG,"After download and face detection: faces.length="+faces.size());

                        //first face
                        Rect potraitBoundingBox = FaceCropUtils.getPortraitBoundingBox(bitmap, faces.get(0).getBoundingBox(),2.2f);
                        Bitmap faceBitmap = ImageCropUtil.cropImage(bitmap, potraitBoundingBox);
                        loadImageToView(faceBitmap, celebPhoto);

                        if(faces.size()>1) {
                            HashMap<Integer, float[]> faceVectors = new HashMap<>();
                            generateAllFaceEmbedding(bitmap, faces, 0, faceVectors, new allFaceEmbeddingGenerated() {
                                @Override
                                public void allEmbeddingDone() {
                                    ArrayList<FaceData> fds = new ArrayList<>();

                                    for (int x : faceVectors.keySet()) {
                                        float[] embedding = faceVectors.get(x);
                                        fds.add(new FaceData("" + x, embedding));
                                    }

                                    List<FaceMatcher.Result> res = FaceMatcher.findTopMatchesPQ(selfPhotoEmbedding, fds, 1);

                                    if (!res.isEmpty()) {
                                        int index = Integer.parseInt(res.get(0).face.name);
                                        Rect potraitBoundingBoxMatched = FaceCropUtils.getPortraitBoundingBox(bitmap, faces.get(index).getBoundingBox(), 2.9f);
                                        Bitmap faceBitmapMatched = ImageCropUtil.cropImage(bitmap, potraitBoundingBoxMatched);
                                        loadImageToView(faceBitmapMatched, celebPhoto);
                                    }
                                }
                            });
                        }
                    }catch (Exception e){
                        e.printStackTrace();
                    }



                }

            }
        });
    }

    interface allFaceEmbeddingGenerated{
        void allEmbeddingDone();
    }

    private void generateAllFaceEmbedding(Bitmap bitmap, List<Face> faces, int index,  HashMap<Integer, float[]> faceVectors, allFaceEmbeddingGenerated listener){

        if(index >= faces.size()){
            if(listener!=null){
                listener.allEmbeddingDone();
            }
            return;
        }

        Rect potraitBox = FaceCropUtils.getPortraitBoundingBox(bitmap, faces.get(index).getBoundingBox());
        Bitmap faceBmp = ImageCropUtil.cropImage(bitmap, potraitBox);

        engine.getFaceEmbedding(faceBmp ,
                new FaceEngine.Callback() {
                    @Override
                    public void onSuccess(float[] embedding) {
                        faceVectors.put(index, embedding);
                        generateAllFaceEmbedding(bitmap, faces, index+1,faceVectors, listener);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        e.printStackTrace();
                    }
                });


    }


    /**
     * Face Chooser section
     */

    private void openFaceChooser(Bitmap bitmap, List<Face> faces){
        faceChooserLin.removeAllViews();
        faceChooserHolder.setVisibility(VISIBLE);

        for(int i=0; i<faces.size();i++){
            Bitmap bitmapCopy = bitmap.copy(bitmap.getConfig(), true);
            Rect potraitBoundingBox = FaceCropUtils.getPortraitBoundingBox(bitmap,faces.get(i).getBoundingBox(),1.8f);
            Bitmap faceBitmap = ImageCropUtil.cropImage(bitmapCopy, potraitBoundingBox);

            View v = LayoutInflater.from(context).inflate(R.layout.item_face,faceChooserLin, false);
            ((ImageView)(v.findViewById(R.id.facePhoto))).setImageBitmap(faceBitmap);
            v.setOnClickListener(v1 -> {
                hideAll();
                oCScreenCard.setVisibility(VISIBLE);
                selfPhoto.setImageBitmap(faceBitmap);
                detectOralCancer(faceBitmap);
                //searchFace(faceBitmap);
            });
            faceChooserLin.addView(v);
            Log.d(TAG,"#"+i+" face : shown");
        }
    }

    /**
     * IMAGE SELECTION ROTATOR
     */

    private void setupSelectionRotator(){
        oCScreenPhotoRotateDoneBtn.setOnClickListener(btn->{
            try{
                hideAll();
                oCScreenCard.setVisibility(VISIBLE);
                //todo parallally run mouth cavity detection
                imageFacesDetector.detectFacesAsync(selectedBitmap,"selectedImage");
                detectOralCancer(selectedBitmap);
            }catch (Exception e){}

        });

        oCScreenPhotoRotateBtn.setOnClickListener(btn -> {
            selectedBitmap = rotateBitmap(selectedBitmap,270);
            oCScreenRotatePhoto.setImageBitmap(selectedBitmap);
        });
    }

    private void showRotator(Bitmap bitmap){
        selectedBitmap = bitmap.copy(bitmap.getConfig(),true);

        hideAll();
        oCScreenPhotoRotateHolder.setVisibility(VISIBLE);
        oCScreenRotatePhoto.setImageBitmap(selectedBitmap);

    }

    /**
     * Rotates a given Bitmap by the specified degrees.
     *
     * @param source The original Bitmap to rotate.
     * @param degrees The angle of rotation (e.g., 90, 180, 270).
     * @return A new rotated Bitmap instance.
     */
    public static Bitmap rotateBitmap(Bitmap source, float degrees) {
        if (source == null) {
            return null;
        }

        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);

        return Bitmap.createBitmap(
                source,
                0, 0,
                source.getWidth(),
                source.getHeight(),
                matrix,
                true
        );
    }



    /**
     * IMAGE PICKER SECTION
     */

    private void setupImagePicker(){
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK
                            && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        onImageSelected(imageUri);
                    }
                });
    }

    private void onImageSelected(Uri imageUri) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), imageUri);
            //((ImageView)findViewById(R.id.photo)).setImageBitmap(bitmap);

            showRotator(bitmap);
//            hideAll();
//            oCScreenCard.setVisibility(VISIBLE);
//            imageFacesDetector.detectFacesAsync(bitmap,"selectedImage");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    //share function
    /**
     * Screenshot and share
     */
    private void screenShotAndShare(){
        oCScreenRel.findViewById(R.id.oCScreenAppInfo).setVisibility(VISIBLE);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                String shareText = context.getString(R.string.share_msg) + " " +
                        context.getString(R.string.download) + "  http://play.google.com/store/apps/details?id=" +
                        context.getPackageName();

                ScreenShotUtil.getBitmapFromViewV3(oCScreenRel, shareText);
            }
        }, 256);
    }

}