package com.example.plantcatalog.ui;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

public class ZoomableImageView extends AppCompatImageView {

    private final Matrix matrix = new Matrix();
    private final float[] matrixValues = new float[9];

    private float minScale = 1f;
    private float maxScale = 5f;
    private float currentScale = 1f;
    private boolean initialized = false;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    public ZoomableImageView(@NonNull Context context) {
        this(context, null);
    }

    public ZoomableImageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ZoomableImageView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setScaleType(ScaleType.MATRIX);

        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        initialized = false;
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed || !initialized) {
            fitToScreen();
        }
    }

    public void resetZoom() {
        fitToScreen();
    }

    private void fitToScreen() {
        Drawable d = getDrawable();
        int viewW = getWidth();
        int viewH = getHeight();
        if (d == null || viewW == 0 || viewH == 0) {
            return;
        }
        int dw = d.getIntrinsicWidth();
        int dh = d.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) {
            return;
        }

        float scaleX = (float) viewW / dw;
        float scaleY = (float) viewH / dh;
        minScale = Math.min(scaleX, scaleY);
        maxScale = minScale * 5f;
        currentScale = minScale;

        float redundantX = (viewW - dw * minScale) / 2f;
        float redundantY = (viewH - dh * minScale) / 2f;

        matrix.reset();
        matrix.postScale(minScale, minScale);
        matrix.postTranslate(redundantX, redundantY);
        setImageMatrix(matrix);
        initialized = true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        boolean handled = scaleDetector.onTouchEvent(event);
        handled = gestureDetector.onTouchEvent(event) || handled;
        return handled || super.onTouchEvent(event);
    }

    private void fixTranslation() {
        Drawable d = getDrawable();
        if (d == null) return;

        RectF rect = new RectF(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        matrix.mapRect(rect);

        float viewW = getWidth();
        float viewH = getHeight();
        float deltaX = 0f;
        float deltaY = 0f;

        if (rect.width() <= viewW) {
            deltaX = (viewW - rect.width()) / 2f - rect.left;
        } else if (rect.left > 0) {
            deltaX = -rect.left;
        } else if (rect.right < viewW) {
            deltaX = viewW - rect.right;
        }

        if (rect.height() <= viewH) {
            deltaY = (viewH - rect.height()) / 2f - rect.top;
        } else if (rect.top > 0) {
            deltaY = -rect.top;
        } else if (rect.bottom < viewH) {
            deltaY = viewH - rect.bottom;
        }

        matrix.postTranslate(deltaX, deltaY);
        setImageMatrix(matrix);
    }

    private float getMatrixScale() {
        matrix.getValues(matrixValues);
        return matrixValues[Matrix.MSCALE_X];
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(@NonNull ScaleGestureDetector detector) {
            float factor = detector.getScaleFactor();
            float prevScale = getMatrixScale();
            float targetScale = prevScale * factor;

            if (targetScale < minScale) {
                factor = minScale / prevScale;
            } else if (targetScale > maxScale) {
                factor = maxScale / prevScale;
            }

            matrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
            currentScale = getMatrixScale();
            fixTranslation();
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            return true;
        }

        @Override
        public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2,
                                float distanceX, float distanceY) {
            if (currentScale > minScale * 1.01f) {
                matrix.postTranslate(-distanceX, -distanceY);
                fixTranslation();
                return true;
            }
            return false;
        }

        @Override
        public boolean onDoubleTap(@NonNull MotionEvent e) {
            float prevScale = getMatrixScale();
            if (prevScale > minScale * 1.2f) {
                fitToScreen();
            } else {
                float target = minScale * 2.5f;
                float factor = target / prevScale;
                matrix.postScale(factor, factor, e.getX(), e.getY());
                currentScale = getMatrixScale();
                fixTranslation();
            }
            return true;
        }
    }
}
