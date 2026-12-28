package com.offlinew.ocsreening.liveMatch;

import com.google.mlkit.vision.common.PointF3D;
import com.google.mlkit.vision.facemesh.FaceMesh;
import com.google.mlkit.vision.facemesh.FaceMeshPoint;
import java.util.List;

/**
 * Uses the standard MediaPipe/ML Kit 468-point topology:
 * 13/14 = inner upper/lower lip; 78/308 = left/right mouth corners.
 * Ratio = inner-lip distance / mouth width. Tune threshold on target devices.
 */
public final class MouthOpennessAnalyzer {
    private static final int UPPER_INNER_LIP = 13;
    private static final int LOWER_INNER_LIP = 14;
    private static final int LEFT_MOUTH_CORNER = 78;
    private static final int RIGHT_MOUTH_CORNER = 308;

    public MouthMetrics analyze(FaceMesh mesh) {
        if (mesh == null) return MouthMetrics.noFace();
        List<FaceMeshPoint> points = mesh.getAllPoints();
        int max = Math.max(Math.max(UPPER_INNER_LIP, LOWER_INNER_LIP),
                Math.max(LEFT_MOUTH_CORNER, RIGHT_MOUTH_CORNER));
        if (points == null || points.size() <= max) return MouthMetrics.noFace();
        PointF3D upper = points.get(UPPER_INNER_LIP).getPosition();
        PointF3D lower = points.get(LOWER_INNER_LIP).getPosition();
        PointF3D left = points.get(LEFT_MOUTH_CORNER).getPosition();
        PointF3D right = points.get(RIGHT_MOUTH_CORNER).getPosition();
        float opening = distance(upper, lower);
        float width = distance(left, right);
        if (width < 1f) return MouthMetrics.noFace();
        return new MouthMetrics(opening / width, opening, width, true);
    }
    private static float distance(PointF3D a, PointF3D b) {
        return (float)Math.hypot(a.getX() - b.getX(), a.getY() - b.getY());  //to modify for 3d
    }
}
