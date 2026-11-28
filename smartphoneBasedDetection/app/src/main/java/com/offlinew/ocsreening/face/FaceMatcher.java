package com.offlinew.ocsreening.face;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class FaceMatcher {

    public static class Result {

        public FaceData face;
        public float similarity;

        public Result(FaceData face, float similarity) {
            this.face = face;
            this.similarity = similarity;
        }
    }

    public static Result findBestMatch(float[] embedding, List<FaceData> database) {

        FaceData bestFace = null;
        float bestScore = -1f;
        for (FaceData face : database) {
            float score = cosineSimilarity(embedding, face.embedding);
            if (score > bestScore) {
                bestScore = score;
                bestFace = face;
            }
        }

        if (bestFace == null) {
            return null;
        }

        return new Result(bestFace, bestScore);
    }

    public static List<Result> findTopMatchesNormalSort(float[] embedding, List<FaceData> database, int topN) {
        List<Result> results = new ArrayList<>();

        for (FaceData face : database) {
            float score = cosineSimilarity(embedding, face.embedding);
            results.add(new Result(face, score));
        }

        results.sort((a, b) -> Float.compare(b.similarity, a.similarity));

        if (results.size() > topN) {
            return new ArrayList<>(results.subList(0, topN));
        }

        return results;
    }

    public static List<Result> findTopMatchesPQ(float[] embedding, List<FaceData> database, int topN) {
        PriorityQueue<Result> pq = new PriorityQueue<>(Comparator.comparingDouble(r -> r.similarity));

        for (FaceData face : database) {
            float score = cosineSimilarity(embedding, face.embedding);
            if (pq.size() < topN) {
                pq.offer(new Result(face, score));
            } else if (score > pq.peek().similarity) {
                pq.poll();
                pq.offer(new Result(face, score));
            }
        }

        List<Result> results = new ArrayList<>(pq);
        results.sort((a, b) -> Float.compare(b.similarity, a.similarity));

        return results;
    }

    public static float cosineSimilarity(float[] a, float[] b) {
        float dot = 0f;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
        }
        return dot;
    }
}