package com.offlinew.ocsreening.oralC;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import com.offlinew.ocsreening.Log.Log;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class OralCancerEngine {

    private final Interpreter interpreter;

    private final int inputWidth;
    private final int inputHeight;
    private final int inputChannels;

    private final int outputSize;

    private final String[] labels;

    public interface Callback {
        void onSuccess(Prediction[] predictions);
        void onFailure(Exception e);
    }

    public static class Prediction {

        public final String label;
        public final float confidence;
        public final int classIndex;

        public Prediction(
                String label,
                float confidence,
                int classIndex) {

            this.label = label;
            this.confidence = confidence;
            this.classIndex = classIndex;
        }

        @Override
        public String toString() {
            return label + ": " + (confidence * 100f) + "%";
        }
    }

    public OralCancerEngine(Context context) throws IOException {

        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);
        interpreter = new Interpreter(loadModelFile(context), options);

        // Read actual input tensor dimensions

        Tensor inputTensor = interpreter.getInputTensor(0);

        int[] inputShape = inputTensor.shape();

        if (inputShape.length != 4 || inputShape[0] != 1 || inputShape[3] != 3) {
            interpreter.close();

            throw new IllegalArgumentException("Expected model input [1, height, width, 3]. " + "Actual: " + java.util.Arrays.toString(inputShape));
        }

        if (inputTensor.dataType() != DataType.FLOAT32) {
            interpreter.close();
            throw new IllegalArgumentException("This implementation expects FLOAT32 input. " + "Actual: " + inputTensor.dataType());
        }

        inputHeight = inputShape[1];
        inputWidth = inputShape[2];
        inputChannels = inputShape[3];

        // Read actual output tensor dimensions

        Tensor outputTensor = interpreter.getOutputTensor(0);
        int[] outputShape = outputTensor.shape();
        if (outputTensor.dataType() != DataType.FLOAT32) {
            interpreter.close();
            throw new IllegalArgumentException("This implementation expects FLOAT32 output. " + "Actual: " + outputTensor.dataType());
        }

        if (outputShape.length != 2 || outputShape[0] != 1) {
            interpreter.close();
            throw new IllegalArgumentException("Expected model output [1, classes]. " + "Actual: " + java.util.Arrays.toString(outputShape));
        }

        outputSize = outputShape[1];

        // Load class labels

        labels = loadLabels(context);

        if (labels.length != outputSize) {
            interpreter.close();
            throw new IllegalArgumentException("Label count (" + labels.length + ") does not match model output (" + outputSize + ")");
        }

        // Debug model information

        Log.d("ORAL_TFLITE", "Input shape: " + java.util.Arrays.toString(inputShape));

        Log.d("ORAL_TFLITE", "Input size: " + inputWidth + " x " + inputHeight);
        Log.d("ORAL_TFLITE", "Output shape: " +  java.util.Arrays.toString(outputShape));
        Log.d("ORAL_TFLITE", "Labels: " + java.util.Arrays.toString(labels));
    }

    // Load model from assets

    private MappedByteBuffer loadModelFile(
            Context context) throws IOException {

        try (AssetFileDescriptor descriptor = context.getAssets().openFd("oral_cancer_classifier.tflite")) {
            try (FileInputStream inputStream = new FileInputStream(descriptor.getFileDescriptor())) {
                FileChannel channel = inputStream.getChannel();
                return channel.map(FileChannel.MapMode.READ_ONLY, descriptor.getStartOffset(), descriptor.getDeclaredLength());
            }
        }
    }

    // Load labels.txt

    private String[] loadLabels(
            Context context) throws IOException {

        List<String> labelList =
                new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open("labels.txt")))) {
            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    labelList.add(line);
                }
            }
        }

        return labelList.toArray(new String[0]);
    }

    // Run oral cancer classification

    public void classify(Bitmap originalBitmap, Callback callback) {
        try {
            if (originalBitmap == null || originalBitmap.isRecycled()) {
                throw new IllegalArgumentException("Invalid oral image");
            }

            // Resize image according to model input
            Bitmap resized = Bitmap.createScaledBitmap(originalBitmap, inputWidth, inputHeight, true);

            // Prepare input buffer
            ByteBuffer input = ByteBuffer.allocateDirect(1 * inputWidth * inputHeight * inputChannels * 4);

            input.order(ByteOrder.nativeOrder());

            int[] pixels = new int[inputWidth * inputHeight];

            resized.getPixels(pixels, 0, inputWidth, 0, 0, inputWidth, inputHeight);

            // RGB preprocessing
            // Matches original Flutter imageMean=0,
            // imageStd=255 behavior.

            for (int pixel : pixels) {
                float r = ((pixel >> 16) & 0xFF) / 255.0f;
                float g = ((pixel >> 8) & 0xFF) / 255.0f;
                float b = (pixel & 0xFF) / 255.0f;

                input.putFloat(r);
                input.putFloat(g);
                input.putFloat(b);
            }

            input.rewind();

            // Run TensorFlow Lite

            float[][] output = new float[1][outputSize];
            interpreter.run(input, output);
            // Convert outputs into predictions

            List<Prediction> resultList = new ArrayList<>();
            for (int i = 0; i < outputSize; i++) {
                float score = output[0][i];
                if (Float.isNaN(score) || Float.isInfinite(score)) {
                    throw new IllegalStateException("Invalid model output");
                }

                resultList.add(new Prediction(labels[i], score, i));
            }

            // Highest score first

            Collections.sort(resultList,
                    new Comparator<Prediction>() {
                        @Override
                        public int compare(Prediction a, Prediction b) {
                            return Float.compare(b.confidence, a.confidence);
                        }
                    }
            );

            callback.onSuccess(resultList.toArray(new Prediction[0]));

            if (resized != originalBitmap) {
                resized.recycle();
            }

        } catch (Exception e) {
            callback.onFailure(e);
        }
    }

    // Get highest prediction

    public Prediction getTopPrediction(Prediction[] predictions) {
        if (predictions == null || predictions.length == 0) {
            return null;
        }

        return predictions[0];
    }

    // Release interpreter

    public void close() {

        if (interpreter != null) {
            interpreter.close();
        }
    }
}
