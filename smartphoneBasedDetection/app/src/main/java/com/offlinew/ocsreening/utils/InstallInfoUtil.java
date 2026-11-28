package com.offlinew.ocsreening.utils;

import android.content.Context;

import com.offlinew.ocsreening.Log.Log;

public class InstallInfoUtil {
    private static long freeTimeMs = 420_000; // 7 minutes

    private static long timeMsSinceInstall(Context context){
        long msSinceInstall = 1000_000;

        try {
            long installedAt = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0)
                    .firstInstallTime;
            msSinceInstall = (System.currentTimeMillis() - installedAt);
        }catch (Exception ignored){}

        Log.d("APP_INFO", "ms since install: " + msSinceInstall);

        return msSinceInstall;
    }

    public static boolean isFreeTimeElapsed(Context context){
        return timeMsSinceInstall(context)>freeTimeMs;
    }
}
