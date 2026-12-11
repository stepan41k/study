package com.example.subscription.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.subscription.R;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Custom Canvas view that shows two things at once:
 *
 * 1. A ring gauge with the share of occupied user seats of the selected plan.
 * 2. A savings scale comparing "12 monthly payments" with the yearly price.
 *
 * All Paint/RectF/FontMetrics/NumberFormat objects are created in the
 * constructor. onDraw only draws with existing objects — no allocations.
 */
public class TariffMeterView extends View {
    private static final int SECTION_NONE = -1;
    private static final int SECTION_MONTHLY = 0;
    private static final int SECTION_ANNUAL = 1;

    public interface OnTermClickListener {
        void onTermClick(boolean annual);
    }

    private final Paint ringTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bigValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint monthlyBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint annualBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint savingsPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint.FontMetrics labelMetrics;
    private final Paint.FontMetrics titleMetrics;
    private final Paint.FontMetrics bigValueMetrics;
    private final Paint.FontMetrics savingsMetrics;

    private final RectF ringRect = new RectF();
    private final RectF barRect = new RectF();
    private final RectF monthlyTouchRect = new RectF();
    private final RectF annualTouchRect = new RectF();

    private final NumberFormat numberFormat =
            NumberFormat.getIntegerInstance(new Locale("ru", "RU"));
    private final float density;
    private final float padding;
    private final float ringStrokeWidth;
    private final float barHeight;
    private final float rowGap;

    private final String fillLabel;
    private final String savingsLabel;
    private final String perMonthSuffix;
    private final String perYearSuffix;
    private final String monthlyLabel;
    private final String annualLabel;

    private float fillTarget;
    private float fillDisplay;
    private float monthlyBarTarget;
    private float annualBarTarget;
    private float monthlyBarDisplay;
    private float annualBarDisplay;
    private float barScaleMax = 1f;

    private String percentText = "0%";
    private String monthlyValueText = "";
    private String annualValueText = "";
    private String savingsValueText = "";
    private String detailsText = "";
    private boolean annualSelected;
    private int pressedSection = SECTION_NONE;

    private ValueAnimator animator;
    private OnTermClickListener termClickListener;

    public TariffMeterView(Context context) {
        this(context, null);
    }

    public TariffMeterView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TariffMeterView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        density = getResources().getDisplayMetrics().density;
        padding = dp(14);
        ringStrokeWidth = dp(14);
        barHeight = dp(18);
        rowGap = dp(12);

        int textColor = ContextCompat.getColor(context, R.color.meter_text);
        int mutedTextColor = ContextCompat.getColor(context, R.color.meter_label);
        int trackColor = ContextCompat.getColor(context, R.color.meter_track);
        int ringColor = ContextCompat.getColor(context, R.color.meter_ring_fill);
        int monthlyColor = ContextCompat.getColor(context, R.color.meter_monthly);
        int annualColor = ContextCompat.getColor(context, R.color.meter_annual);
        int savingsColor = ContextCompat.getColor(context, R.color.meter_savings);
        int highlightColor = ContextCompat.getColor(context, R.color.meter_highlight);

        float textSize = sp(13);
        String fillLabelAttr = null;
        String savingsLabelAttr = null;

        if (attrs != null) {
            TypedArray array = context.obtainStyledAttributes(attrs, R.styleable.TariffMeterView);
            try {
                fillLabelAttr = array.getString(R.styleable.TariffMeterView_tmFillLabel);
                savingsLabelAttr = array.getString(R.styleable.TariffMeterView_tmSavingsLabel);
                textSize = array.getDimension(R.styleable.TariffMeterView_tmTextSize, textSize);
            } finally {
                array.recycle();
            }
        }

        fillLabel = fillLabelAttr != null ? fillLabelAttr : context.getString(R.string.meter_fill_label);
        savingsLabel = savingsLabelAttr != null ? savingsLabelAttr : context.getString(R.string.meter_savings_label);
        perMonthSuffix = context.getString(R.string.meter_per_month);
        perYearSuffix = context.getString(R.string.meter_per_year);
        monthlyLabel = context.getString(R.string.meter_months_label);
        annualLabel = context.getString(R.string.meter_year_label);

        Typeface boldTypeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);

        titlePaint.setTextSize(textSize);
        titlePaint.setColor(mutedTextColor);
        titlePaint.setTypeface(boldTypeface);

        labelPaint.setTextSize(textSize);
        labelPaint.setColor(mutedTextColor);

        valuePaint.setTextSize(textSize);
        valuePaint.setColor(textColor);
        valuePaint.setTypeface(boldTypeface);

        bigValuePaint.setTextSize(sp(30));
        bigValuePaint.setColor(textColor);
        bigValuePaint.setTypeface(boldTypeface);

        savingsPaint.setTextSize(textSize);
        savingsPaint.setColor(savingsColor);
        savingsPaint.setTypeface(boldTypeface);

        ringTrackPaint.setStyle(Paint.Style.STROKE);
        ringTrackPaint.setStrokeWidth(ringStrokeWidth);
        ringTrackPaint.setStrokeCap(Paint.Cap.ROUND);
        ringTrackPaint.setColor(trackColor);

        ringFillPaint.setStyle(Paint.Style.STROKE);
        ringFillPaint.setStrokeWidth(ringStrokeWidth);
        ringFillPaint.setStrokeCap(Paint.Cap.ROUND);
        ringFillPaint.setColor(ringColor);

        barTrackPaint.setStyle(Paint.Style.FILL);
        barTrackPaint.setColor(trackColor);

        monthlyBarPaint.setStyle(Paint.Style.FILL);
        monthlyBarPaint.setColor(monthlyColor);

        annualBarPaint.setStyle(Paint.Style.FILL);
        annualBarPaint.setColor(annualColor);

        highlightPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setStrokeWidth(dp(2));
        highlightPaint.setColor(highlightColor);

        pressedPaint.setStyle(Paint.Style.STROKE);
        pressedPaint.setStrokeWidth(dp(3));
        pressedPaint.setColor(highlightColor);

        labelMetrics = labelPaint.getFontMetrics();
        titleMetrics = titlePaint.getFontMetrics();
        bigValueMetrics = bigValuePaint.getFontMetrics();
        savingsMetrics = savingsPaint.getFontMetrics();
    }

    /**
     * Updates the meter. Strings for onDraw are prepared here, not in onDraw.
     *
     * @param fillFraction   occupied user seats / max users, 0..1
     * @param monthlyTotal   current monthly price
     * @param annualTotal    price for a full year with the yearly discount
     * @param annualSelected true when the yearly term is selected
     * @param detailsText    already formatted resource string with users/storage
     */
    public void setData(float fillFraction,
                        long monthlyTotal,
                        long annualTotal,
                        boolean annualSelected,
                        String detailsText) {
        float newFillTarget = Math.max(0f, Math.min(1f, fillFraction));
        float newMonthlyBarTarget = monthlyTotal * 12f;
        float newAnnualBarTarget = Math.max(0f, annualTotal);
        boolean sizeChanged = Math.abs(newFillTarget - fillTarget) > 0.0001f
                || Math.abs(newMonthlyBarTarget - monthlyBarTarget) > 0.5f
                || Math.abs(newAnnualBarTarget - annualBarTarget) > 0.5f;

        this.fillTarget = newFillTarget;
        this.monthlyBarTarget = newMonthlyBarTarget;
        this.annualBarTarget = newAnnualBarTarget;
        this.barScaleMax = Math.max(1f, Math.max(monthlyBarTarget, annualBarTarget));
        this.annualSelected = annualSelected;
        this.detailsText = detailsText != null ? detailsText : "";

        int fillPercent = Math.round(fillTarget * 100f);
        percentText = fillPercent + "%";
        monthlyValueText = numberFormat.format(monthlyTotal) + perMonthSuffix;
        annualValueText = numberFormat.format(annualTotal) + perYearSuffix;

        long savings = Math.max(0L, (long) monthlyBarTarget - (long) annualBarTarget);
        int savingsPercent = monthlyBarTarget > 0f
                ? Math.round(savings * 100f / monthlyBarTarget)
                : 0;
        savingsValueText = getContext().getString(
                R.string.meter_savings_value,
                numberFormat.format(savings),
                savingsPercent);
        setContentDescription(getContext().getString(
                R.string.meter_description,
                fillPercent,
                numberFormat.format(savings)));

        if (!sizeChanged) {
            fillDisplay = fillTarget;
            monthlyBarDisplay = monthlyBarTarget;
            annualBarDisplay = annualBarTarget;
            invalidate();
            return;
        }

        if (animator != null) {
            animator.cancel();
        }
        final float startFill = fillDisplay;
        final float startMonthly = monthlyBarDisplay;
        final float startAnnual = annualBarDisplay;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(340L);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = animation.getAnimatedFraction();
            fillDisplay = startFill + (fillTarget - startFill) * fraction;
            monthlyBarDisplay = startMonthly + (monthlyBarTarget - startMonthly) * fraction;
            annualBarDisplay = startAnnual + (annualBarTarget - startAnnual) * fraction;
            invalidate();
        });
        animator.start();
        invalidate();
    }

    public void setOnTermClickListener(OnTermClickListener listener) {
        this.termClickListener = listener;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = Math.round(dp(340));
        int width = resolveSize(desiredWidth, widthMeasureSpec);
        int desiredHeight = Math.round(desiredHeightForWidth(width));
        int height = resolveSize(desiredHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    private float desiredHeightForWidth(int width) {
        float ringDiameter = ringDiameterForWidth(width);
        float labelLine = -labelMetrics.ascent + labelMetrics.descent;
        float titleLine = -titleMetrics.ascent + titleMetrics.descent;
        float savingsLine = -savingsMetrics.ascent + savingsMetrics.descent;
        float rowHeight = labelLine + dp(6) + barHeight + rowGap;

        return padding
                + ringDiameter
                + dp(8)
                + labelLine
                + dp(3)
                + labelLine
                + dp(20)
                + titleLine
                + dp(10)
                + rowHeight * 2f
                + savingsLine
                + dp(6)
                + padding;
    }

    private float ringDiameterForWidth(int width) {
        float contentWidth = Math.max(0f, width - padding * 2f);
        float diameter = Math.min(dp(170), contentWidth);
        return Math.max(Math.min(dp(80), contentWidth), diameter);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float ringDiameter = ringDiameterForWidth((int) width);
        float ringLeft = (width - ringDiameter) / 2f;
        float ringTop = padding;
        ringRect.set(ringLeft, ringTop, ringLeft + ringDiameter, ringTop + ringDiameter);

        float inset = ringStrokeWidth / 2f;
        ringRect.inset(inset, inset);
        canvas.drawArc(ringRect, -90f, 360f, false, ringTrackPaint);
        canvas.drawArc(ringRect, -90f, 360f * fillDisplay, false, ringFillPaint);

        float centerX = width / 2f;
        float centerY = ringTop + ringDiameter / 2f;
        float percentBaseline = centerY - (bigValueMetrics.ascent + bigValueMetrics.descent) / 2f;
        canvas.drawText(
                percentText,
                centerX - bigValuePaint.measureText(percentText) / 2f,
                percentBaseline,
                bigValuePaint);

        float labelBaseline = ringTop + ringDiameter + dp(8) - labelMetrics.ascent;
        canvas.drawText(
                fillLabel,
                centerX - labelPaint.measureText(fillLabel) / 2f,
                labelBaseline,
                labelPaint);

        float detailsBaseline = labelBaseline + labelMetrics.descent + dp(3) - labelMetrics.ascent;
        canvas.drawText(
                detailsText,
                centerX - labelPaint.measureText(detailsText) / 2f,
                detailsBaseline,
                labelPaint);

        float sectionTop = detailsBaseline + labelMetrics.descent + dp(20);
        float titleBaseline = sectionTop - titleMetrics.ascent;
        canvas.drawText(savingsLabel, padding, titleBaseline, titlePaint);

        float labelLine = -labelMetrics.ascent + labelMetrics.descent;
        float rowHeight = labelLine + dp(6) + barHeight + rowGap;
        float rowTop = titleBaseline + titleMetrics.descent + dp(10);

        drawSavingsRow(canvas, rowTop, monthlyLabel, monthlyValueText,
                monthlyBarDisplay, monthlyBarPaint, !annualSelected, monthlyTouchRect);
        rowTop += rowHeight;
        drawSavingsRow(canvas, rowTop, annualLabel, annualValueText,
                annualBarDisplay, annualBarPaint, annualSelected, annualTouchRect);

        if (pressedSection == SECTION_MONTHLY) {
            canvas.drawRoundRect(monthlyTouchRect, dp(10), dp(10), pressedPaint);
        } else if (pressedSection == SECTION_ANNUAL) {
            canvas.drawRoundRect(annualTouchRect, dp(10), dp(10), pressedPaint);
        }

        float savingsBaseline = rowTop + rowHeight - rowGap + dp(4) - savingsMetrics.ascent;
        canvas.drawText(savingsValueText, padding, savingsBaseline, savingsPaint);
    }

    private void drawSavingsRow(Canvas canvas,
                                float rowTop,
                                String label,
                                String value,
                                float barValue,
                                Paint barPaint,
                                boolean selected,
                                RectF touchRect) {
        float width = getWidth();
        float labelBaseline = rowTop - labelMetrics.ascent;
        canvas.drawText(label, padding, labelBaseline, labelPaint);

        float valueWidth = valuePaint.measureText(value);
        canvas.drawText(value, width - padding - valueWidth, labelBaseline, valuePaint);

        float barTop = labelBaseline + labelMetrics.descent + dp(6);
        float maxBarWidth = Math.max(0f, width - padding * 2f);
        barRect.set(padding, barTop, padding + maxBarWidth, barTop + barHeight);
        canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, barTrackPaint);

        float filled = barScaleMax > 0f
                ? maxBarWidth * Math.min(1f, barValue / barScaleMax)
                : 0f;
        barRect.right = padding + filled;
        canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, barPaint);

        touchRect.set(padding, rowTop - dp(4), width - padding, barTop + barHeight + dp(6));
        if (selected) {
            canvas.drawRoundRect(touchRect, dp(10), dp(10), highlightPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                int section = hitTest(event.getX(), event.getY());
                if (section != SECTION_NONE) {
                    pressedSection = section;
                    invalidate();
                    return true;
                }
                return super.onTouchEvent(event);

            case MotionEvent.ACTION_UP:
                if (pressedSection != SECTION_NONE) {
                    int pressed = pressedSection;
                    pressedSection = SECTION_NONE;
                    invalidate();
                    if (hitTest(event.getX(), event.getY()) == pressed) {
                        performClick();
                        if (termClickListener != null) {
                            termClickListener.onTermClick(pressed == SECTION_ANNUAL);
                        }
                    }
                    return true;
                }
                break;

            case MotionEvent.ACTION_CANCEL:
                if (pressedSection != SECTION_NONE) {
                    pressedSection = SECTION_NONE;
                    invalidate();
                    return true;
                }
                break;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private int hitTest(float x, float y) {
        if (monthlyTouchRect.contains(x, y)) {
            return SECTION_MONTHLY;
        }
        if (annualTouchRect.contains(x, y)) {
            return SECTION_ANNUAL;
        }
        return SECTION_NONE;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                getResources().getDisplayMetrics());
    }
}
