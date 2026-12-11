package com.example.pharma.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.pharma.R;
import com.example.pharma.domain.Severity;

/**
 * A small custom scale that makes the risk grade visible at a glance: three
 * segments with a marker, not just another line of text.
 */
public class RiskMeterView extends View {
    private final Paint segmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final String[] labels = new String[3];
    private final int[] colors = new int[3];
    private final int inactiveColor;

    private Severity severity;

    public RiskMeterView(Context context) {
        this(context, null);
    }

    public RiskMeterView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public RiskMeterView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        labels[0] = context.getString(R.string.meter_low);
        labels[1] = context.getString(R.string.meter_moderate);
        labels[2] = context.getString(R.string.meter_high);
        colors[0] = ContextCompat.getColor(context, R.color.risk_low);
        colors[1] = ContextCompat.getColor(context, R.color.risk_moderate);
        colors[2] = ContextCompat.getColor(context, R.color.risk_high);
        inactiveColor = ContextCompat.getColor(context, R.color.on_surface_variant);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(11f * getResources().getDisplayMetrics().scaledDensity);
        markerPaint.setColor(ContextCompat.getColor(context, R.color.surface));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        updateDescription();
    }

    public void setSeverity(@Nullable Severity severity) {
        this.severity = severity;
        updateDescription();
        invalidate();
    }

    private void updateDescription() {
        setContentDescription(getContext().getString(
                R.string.meter_description,
                SeverityUi.label(getContext(), severity)));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = UiUtils.dp(getContext(), 320);
        int desiredHeight = UiUtils.dp(getContext(), 48)
                + getPaddingTop()
                + getPaddingBottom();
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float gap = 6f * density;
        float labelHeight = 15f * density;

        float left = getPaddingLeft();
        float right = getWidth() - getPaddingRight();
        float top = getPaddingTop();
        float barHeight = Math.max(
                10f * density,
                getHeight() - getPaddingTop() - getPaddingBottom() - labelHeight - 2f * density);
        float segmentWidth = (right - left - gap * 2f) / 3f;
        int activeIndex = severity == null ? -1 : severity.rank() - 1;

        for (int i = 0; i < 3; i++) {
            float segmentLeft = left + i * (segmentWidth + gap);
            rect.set(segmentLeft, top, segmentLeft + segmentWidth, top + barHeight);
            segmentPaint.setColor(colors[i]);
            segmentPaint.setAlpha(i == activeIndex ? 255 : 70);
            canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, segmentPaint);

            if (i == activeIndex) {
                markerPaint.setAlpha(235);
                canvas.drawCircle(
                        rect.centerX(),
                        rect.centerY(),
                        barHeight * 0.22f,
                        markerPaint);
            }

            boolean active = i == activeIndex;
            labelPaint.setColor(active ? colors[i] : inactiveColor);
            labelPaint.setAlpha(active ? 255 : 190);
            labelPaint.setFakeBoldText(active);
            canvas.drawText(
                    labels[i],
                    rect.centerX(),
                    top + barHeight + 13f * density,
                    labelPaint);
        }
    }

    @Nullable
    public Severity getSeverity() {
        return severity;
    }
}
