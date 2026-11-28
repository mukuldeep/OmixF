package com.offlinew.ocsreening.face;

public class FaceData {

    public String name;
    public float[] embedding;

    public FaceData(
            String name,
            float[] embedding
    ) {

        this.name = name;
        this.embedding = embedding;
    }
}