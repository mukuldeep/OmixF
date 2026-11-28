package com.offlinew.ocsreening.adminSp;

import java.io.File;

public class FileTraversalUtil {

    public interface FileVisitor {
        void onFile(String relFolder,File file);
        void onDirectory(File dir);
    }

    public static void traverse(String base, File root, FileVisitor visitor) {
        if (root == null || !root.exists()) return;

        if (root.isDirectory()) {
            visitor.onDirectory(root);

            File[] files = root.listFiles();
            if (files != null) {
                for (File file : files) {
                    traverse(base+"/"+root.getName(),file, visitor);
                }
            }
        } else {
            visitor.onFile(base,root);
        }
    }
}