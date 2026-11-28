package com.offlinew.ocsreening.compOCScreening;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import com.offlinew.ocsreening.R;

public class PlayStoreLoadingView extends View {

    private Paint paint;
    private RectF rectF;
    private float startAngle = -90;
    private float sweepAngle = 0;
    private int colorIndex = 0;
    
    private final int[] googleColors = {
        getContext().getColor(R.color.google_blue),
        getContext().getColor(R.color.google_red),
        getContext().getColor(R.color.google_yellow),
        getContext().getColor(R.color.google_green)
    };

    public PlayStoreLoadingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(24f); // Adjust thickness
        paint.setStrokeCap(Paint.Cap.ROUND); // Gives it the "curly" rounded ends
        
        rectF = new RectF();
        startAnimation();
    }

    private void startAnimation() {
        ValueAnimator animator = ValueAnimator.ofFloat(0, 360);
        animator.setDuration(1000);
        animator.setInterpolator(new LinearInterpolator());
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(animation -> {
            float value = (float) animation.getAnimatedValue();
            
            // Rotate the entire arc
            startAngle = value - 90;
            
            // Create the expanding/contracting effect
            // Sinusoidal movement makes it feel organic like Play Store
            sweepAngle = (float) (Math.sin(Math.toRadians(value)) * 180) + 180;
            if (sweepAngle < 30) sweepAngle = 30; // Minimum tail length

            invalidate();
        });

        // Change color every time the loop resets
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationRepeat(android.animation.Animator animation) {
                colorIndex = (colorIndex + 1) % googleColors.length;
            }
        });

        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        float padding = paint.getStrokeWidth() / 2;
        rectF.set(padding, padding, getWidth() - padding, getHeight() - padding);
        
        paint.setColor(googleColors[colorIndex]);
        
        // Draw the curly arc
        canvas.drawArc(rectF, startAngle, sweepAngle, false, paint);
    }
}