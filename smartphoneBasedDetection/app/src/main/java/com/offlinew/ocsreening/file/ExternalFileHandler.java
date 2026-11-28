package com.offlinew.ocsreening.file;

import android.os.Environment;

import java.io.File;

public class ExternalFileHandler {


    // returns
    public static File getPictureDirectory(){
        File dcimDirectory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM);
        if (!dcimDirectory.exists()) {
            dcimDirectory.mkdirs();
        }
        File autoCutAIPublicDirectory = new File(dcimDirectory,"CelebMatch");
        if (!autoCutAIPublicDirectory.exists()) {
            autoCutAIPublicDirectory.mkdirs();
        }

        return autoCutAIPublicDirectory;
    }

//    public static File getOffLineDirectory(){
//        File exDirectory = Environment.getDataDirectory();
//        File offlinePublicDirectory = null;
//        if (exDirectory.exists()) {
//            offlinePublicDirectory = new File(exDirectory, "OffLine");
//            if (!offlinePublicDirectory.exists()) {
//                offlinePublicDirectory.mkdirs();
//            }
//        }
//        return offlinePublicDirectory;
//    }


}
