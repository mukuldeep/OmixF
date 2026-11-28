package com.offlinew.ocsreening.face;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.offlinew.ocsreening.Log.Log;

import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;

public class FaceEngine {

    private static final int INPUT_SIZE = 112;
    private static final int EMBEDDING_SIZE = 192;

    private final Interpreter interpreter;
    private final FaceDetector detector;

    public interface Callback {
        void onSuccess(float[] embedding);
        void onFailure(Exception e);
    }

    public FaceEngine(Context context) throws IOException {

        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);

        interpreter = new Interpreter(
                loadModelFile(context),
                options
        );

        //check input tensor size
        Tensor inputTensor = interpreter.getInputTensor(0);
        Log.d("TFLITE", "Shape = " + Arrays.toString(inputTensor.shape()));
        Log.d("TFLITE", "DataType = " + inputTensor.dataType());

        //interpreter.resizeInput(0, new int[]{1,112,112,3});
//        interpreter.allocateTensors();

        //check input tensor size
        Tensor inputTensor2 = interpreter.getInputTensor(0);
        Log.d("TFLITE", "Shape = " + Arrays.toString(inputTensor2.shape()));
        Log.d("TFLITE", "DataType = " + inputTensor2.dataType());

        FaceDetectorOptions faceOptions =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(
                                FaceDetectorOptions.PERFORMANCE_MODE_FAST
                        )
                        .build();
//        FaceDetectorOptions highAccuracyOpts =
//                new FaceDetectorOptions.Builder()
//                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
//                        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
//                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
//                        .build();

        detector = FaceDetection.getClient(faceOptions);//faceOptions
    }

    private MappedByteBuffer loadModelFile(Context context)
            throws IOException {

        FileInputStream inputStream =
                new FileInputStream(
                        context.getAssets()
                                .openFd("mobile_face_net.tflite")
                                .getFileDescriptor()
                );

        FileChannel channel = inputStream.getChannel();

        long startOffset =
                context.getAssets()
                        .openFd("mobile_face_net.tflite")
                        .getStartOffset();

        long declaredLength =
                context.getAssets()
                        .openFd("mobile_face_net.tflite")
                        .getDeclaredLength();

        return channel.map(
                FileChannel.MapMode.READ_ONLY,
                startOffset,
                declaredLength
        );
    }

    public void getFaceEmbedding(
            Bitmap bitmapX,
            Callback callback
    ) {

        Bitmap bitmap = bitmapX.copy(bitmapX.getConfig(), false);
        InputImage image = InputImage.fromBitmap(bitmap, 0);

        detector.process(image)
                .addOnSuccessListener(faces -> {

                    if (faces.isEmpty()) {
                        callback.onFailure(
                                new Exception("No face detected")
                        );
                        return;
                    }

                    Face face = faces.get(0);

                    Bitmap cropped =
                            cropFace(
                                    bitmap,
                                    face.getBoundingBox()
                            );

                    Bitmap resized =
                            Bitmap.createScaledBitmap(
                                    cropped,
                                    INPUT_SIZE,
                                    INPUT_SIZE,
                                    true
                            );

                    float[] embedding =
                            runEmbedding(resized);

                    normalize(embedding);

                    callback.onSuccess(embedding);

                })
                .addOnFailureListener(callback::onFailure);
    }

    private Bitmap cropFace(Bitmap bitmap, Rect rect) {

        int x = Math.max(rect.left, 0);
        int y = Math.max(rect.top, 0);

        int width =
                Math.min(
                        rect.width(),
                        bitmap.getWidth() - x
                );

        int height =
                Math.min(
                        rect.height(),
                        bitmap.getHeight() - y
                );

        return Bitmap.createBitmap(
                bitmap,
                x,
                y,
                width,
                height
        );
    }

//    private float[] runEmbedding(Bitmap bitmap) {
//
//        ByteBuffer input = ByteBuffer.allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * 3 * 4);
//
//        input.order(ByteOrder.nativeOrder());
//
//        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
//
//        bitmap.getPixels(pixels, 0, INPUT_SIZE,0, 0, INPUT_SIZE, INPUT_SIZE);
//
//        for (int pixel : pixels) {
//
//            float r = ((pixel >> 16) & 0xFF);
//            float g = ((pixel >> 8) & 0xFF);
//            float b = (pixel & 0xFF);
//
//            input.putFloat((r - 127.5f) / 128f);
//            input.putFloat((g - 127.5f) / 128f);
//            input.putFloat((b - 127.5f) / 128f);
//        }
//
//        float[][] output =
//                new float[1][EMBEDDING_SIZE];
//
//        interpreter.run(input, output);
//
//        return output[0];
//    }

    private float[] runEmbedding(Bitmap bitmap) {

        float[][][][] input = new float[2][112][112][3];

        for (int y = 0; y < 112; y++) {
            for (int x = 0; x < 112; x++) {

                int pixel = bitmap.getPixel(x, y);

                float r = ((pixel >> 16) & 0xFF) / 255.0f;
                float g = ((pixel >> 8) & 0xFF) / 255.0f;
                float b = (pixel & 0xFF) / 255.0f;

                // First image
                input[0][y][x][0] = r;
                input[0][y][x][1] = g;
                input[0][y][x][2] = b;

                // Same image again
                input[1][y][x][0] = r;
                input[1][y][x][1] = g;
                input[1][y][x][2] = b;
            }
        }

        float[][] output = new float[2][EMBEDDING_SIZE];

        interpreter.run(input, output);

        // Return embedding from first image
        return output[0];
    }

    private void normalize(float[] embedding) {

        float sum = 0f;

        for (float v : embedding) {
            sum += v * v;
        }

        float norm = (float) Math.sqrt(sum);

        for (int i = 0; i < embedding.length; i++) {
            embedding[i] /= norm;
        }
    }
}