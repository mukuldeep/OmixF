package com.offlinew.ocsreening.utils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;


/**
 * Usage
 * File file = new File(
 *         getExternalFilesDir(null),
 *         "video.mp4"
 * );
 *
 * FileDownloader.download(
 *         "https://example.com/video.mp4",
 *         file,
 *         new FileDownloader.DownloadListener() {
 *
 *             @Override
 *             public void onProgress(int percent) {
 *                 runOnUiThread(() ->
 *                         progressBar.setProgress(percent)
 *                 );
 *             }
 *
 *             @Override
 *             public void onSuccess(File file) {
 *                 runOnUiThread(() ->
 *                         Toast.makeText(
 *                                 MainActivity.this,
 *                                 "Downloaded: " + file.getAbsolutePath(),
 *                                 Toast.LENGTH_LONG
 *                         ).show()
 *                 );
 *             }
 *
 *             @Override
 *             public void onError(Exception e) {
 *                 e.printStackTrace();
 *             }
 *         }
 * );
 */


public class FileDownloader {

    public interface DownloadListener {
        void onProgress(int percent);
        void onSuccess(File file);
        void onError(Exception e);
    }

    public static void download(
            String fileUrl,
            File outputFile,
            DownloadListener listener
    ) {

        new Thread(() -> {

            HttpURLConnection connection = null;
            InputStream inputStream = null;
            FileOutputStream outputStream = null;

            try {

                URL url = new URL(fileUrl);

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.connect();

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw new Exception(
                            "HTTP Error: " + responseCode
                    );
                }

                int fileLength = connection.getContentLength();

                inputStream = connection.getInputStream();
                outputStream = new FileOutputStream(outputFile);

                byte[] buffer = new byte[8192];
                long totalRead = 0;
                int count;
                int lastProgress = -1;

                while ((count = inputStream.read(buffer)) != -1) {

                    outputStream.write(buffer, 0, count);

                    totalRead += count;

                    if (fileLength > 0) {
                        int progress =
                                (int) ((totalRead * 100) / fileLength);

                        if (progress != lastProgress) {
                            lastProgress = progress;

                            if (listener != null) {
                                listener.onProgress(progress);
                            }
                        }
                    }
                }

                outputStream.flush();

                if (listener != null) {
                    listener.onSuccess(outputFile);
                }

            } catch (Exception e) {

                if (listener != null) {
                    listener.onError(e);
                }

            } finally {

                try {
                    if (inputStream != null) inputStream.close();
                } catch (Exception ignored) {
                }

                try {
                    if (outputStream != null) outputStream.close();
                } catch (Exception ignored) {
                }

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }
}