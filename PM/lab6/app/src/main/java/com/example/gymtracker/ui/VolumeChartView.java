package com.example.gymtracker.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Собственный View: столбчатая динамика объёма за дни.
 * Paint создаются один раз; onDraw только переиспользует готовые RectF и данные.
 */
public class VolumeChartView extends View {
    public interface ChartPoint {
        String getLabel();
        float getValue();
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint();

    private final List<ChartPoint> points = new ArrayList<>();
    private final RectF barRect = new RectF();
    private final RectF backgroundRect = new RectF();

    private int width, height;
    private float maxValue;
    private int step, barWidth, topPad, bottomPad, labelHeight;
    private boolean measured;

    public VolumeChartView(Context context) {
        this(context, null);
    }

    public VolumeChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        trackPaint.setColor(Color.parseColor("#E6E1DC"));
        barPaint.setColor(Color.parseColor("#00695C"));
        labelPaint.setColor(Color.parseColor("#79747E"));
        labelPaint.setTextSize(12 * getResources().getDisplayMetrics().density);
    }

    public void setData(List<ChartPoint> data) {
        points.clear();
        float max = 0f;
        if (data != null) {
            for (ChartPoint point : data) {
                points.add(point);
                if (point.getValue() > max) {
                    max = point.getValue();
                }
            }
        }
        maxValue = max > 0 ? max : 1f;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int desiredWidth = (int) (320 * getResources().getDisplayMetrics().density);
        int w = resolveSize(desiredWidth, widthSpec);
        int count = points.size();
        int labelHeightPx = (int) (labelPaint.getTextSize() + 4);
        int desiredHeight = (int) (topPad() + count * (labelHeightPx + 24) + bottomPad());
        int h = resolveSize(desiredHeight, heightSpec);
        width = w;
        height = h;
        measured = true;
        computeLayout();
        setMeasuredDimension(w, h);
    }

    private int topPad() {
        return 20;
    }

    private int bottomPad() {
        return 18;
    }

    private void computeLayout() {
        int count = points.size();
        step = count > 0 ? Math.max(1, width / count) : 1;
        barWidth = Math.max(1, step * 3 / 5);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!measured || points.isEmpty()) {
            return;
        }
        backgroundRect.set(0, 0, width, height);
        canvas.drawRoundRect(backgroundRect, 12, 12, trackPaint);
        int count = points.size();
        for (int i = 0; i < count; i++) {
            ChartPoint point = points.get(i);
            int x = topPad() + i * step + (step - barWidth) / 2;
            float fraction = point.getValue() / maxValue;
            int barHeight = (int) (fraction * (height - topPad() - bottomPad()));
            int top = height - bottomPad() - barHeight;
            barRect.set(x, top, x + barWidth, top + barHeight);
            canvas.drawRoundRect(barRect, 6, 6, barPaint);
            String label = point.getLabel();
            int baseline = top + barHeight + labelHeight() + 4;
            canvas.drawText(label, x, baseline, labelPaint);
        }
    }

    private int labelHeight() {
        return (int) (labelPaint.getTextSize() + 4);
    }
}


