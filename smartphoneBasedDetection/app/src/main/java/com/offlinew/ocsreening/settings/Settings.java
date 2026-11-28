package com.offlinew.ocsreening.settings;

import android.content.Context;

import com.offlinew.ocsreening.db.settingDB.SettingDBShim;

public class Settings {
    private static final String TAG = "Settings";
    Context context;
    public Settings(Context context){
        this.context = context;

    }

    public static String getSetting(Context context, String key, String defaultVal){
        SettingDBShim settingDBShim = new SettingDBShim(context);
        String val = settingDBShim.getSetting(key);
        if(val.equals("")){
            val = defaultVal;
            settingDBShim.setSetting(key,defaultVal);
        }
        return val;
    }

    public static void setSetting(Context context, String key, String val){
        SettingDBShim settingDBShim = new SettingDBShim(context);
        settingDBShim.setSetting(key,val);
    }


}
