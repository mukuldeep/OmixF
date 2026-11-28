package com.offlinew.ocsreening.utils;

import android.graphics.Typeface;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FontUtil {
    public static List<String> getSystemFonts() {
        List<String> fonts = new ArrayList<>();
        try {
            Field field = Typeface.class.getDeclaredField("sSystemFontMap");
            field.setAccessible(true);
            Map<String, Typeface> fontMap =
                    (Map<String, Typeface>) field.get(null);
            fonts.addAll(fontMap.keySet());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fonts;
    }


    public static List<String> getAllTtfFontPaths() {
        List<String> fontPaths = new ArrayList<>();

        String[] fontDirs = {
                "/system/fonts",
                "/system_ext/fonts",
                "/product/fonts",
                "/vendor/fonts"
        };

        for (String dirPath : fontDirs) {
            File dir = new File(dirPath);
            if (!dir.exists() || !dir.isDirectory()) continue;

            File[] files = dir.listFiles();
            if (files == null) continue;

            for (File file : files) {
                if (file.isFile() && file.getName().toLowerCase().endsWith(".ttf")) {
                    fontPaths.add(file.getAbsolutePath());
                }
            }
        }
        return fontPaths;
    }


}
