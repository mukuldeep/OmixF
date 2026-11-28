package com.offlinew.ocsreening.face;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class FaceDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "faces.db";
    private static final int DB_VERSION = 1;

    public FaceDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
                "CREATE TABLE faces (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "name TEXT," +
                        "embedding TEXT)"
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {

    }

    public void insertFace(
            String name,
            float[] embedding
    ) {

        try {

            JSONArray array = new JSONArray();

            for (float v : embedding) {
                array.put(v);
            }

            ContentValues values =
                    new ContentValues();

            values.put("name", name);
            values.put("embedding", array.toString());

            getWritableDatabase()
                    .insert(
                            "faces",
                            null,
                            values
                    );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<FaceData> getAllFaces() {

        List<FaceData> list =
                new ArrayList<>();

        Cursor cursor =
                getReadableDatabase()
                        .rawQuery(
                                "SELECT * FROM faces",
                                null
                        );

        while (cursor.moveToNext()) {

            try {

                String name =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("name")
                        );

                String embeddingStr =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("embedding")
                        );

                JSONArray array =
                        new JSONArray(embeddingStr);

                float[] embedding =
                        new float[array.length()];

                for (int i = 0; i < array.length(); i++) {
                    embedding[i] =
                            (float) array.getDouble(i);
                }

                list.add(
                        new FaceData(
                                name,
                                embedding
                        )
                );

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        cursor.close();

        return list;
    }
}