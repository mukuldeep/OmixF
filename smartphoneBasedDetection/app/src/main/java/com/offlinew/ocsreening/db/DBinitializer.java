package com.offlinew.ocsreening.db;

import android.content.Context;

import com.offlinew.ocsreening.db.kvDB.KvDBShim;
import com.offlinew.ocsreening.db.settingDB.SettingDBShim;


public class DBinitializer {
    public DBinitializer(Context context){

        KvDBShim kvDBShim = new KvDBShim(context);
        kvDBShim.createTable();

        SettingDBShim settingDBShim = new SettingDBShim(context);
        settingDBShim.createTable();


    }
}
