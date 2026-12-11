package com.example.pharma.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

import androidx.core.content.ContextCompat;

import com.example.pharma.R;
import com.example.pharma.domain.Severity;

/** Maps the pure domain grade to colour, icon and Russian label. */
public final class SeverityUi {
    private SeverityUi() {
    }

    public static int color(Context context, Severity severity) {
        if (severity == null) {
            return ContextCompat.getColor(context, R.color.risk_none);
        }
        switch (severity) {
            case HIGH:
                return ContextCompat.getColor(context, R.color.risk_high);
            case MODERATE:
                return ContextCompat.getColor(context, R.color.risk_moderate);
            case LOW:
            default:
                return ContextCompat.getColor(context, R.color.risk_low);
        }
    }

    public static int backgroundColor(Context context, Severity severity) {
        if (severity == null) {
            return ContextCompat.getColor(context, R.color.risk_none_bg);
        }
        switch (severity) {
            case HIGH:
                return ContextCompat.getColor(context, R.color.risk_high_bg);
            case MODERATE:
                return ContextCompat.getColor(context, R.color.risk_moderate_bg);
            case LOW:
            default:
                return ContextCompat.getColor(context, R.color.risk_low_bg);
        }
    }

    public static int iconRes(Severity severity) {
        if (severity == null) {
            return R.drawable.ic_check_circle;
        }
        switch (severity) {
            case HIGH:
            case MODERATE:
                return R.drawable.ic_warning;
            case LOW:
            default:
                return R.drawable.ic_info;
        }
    }

    public static String label(Context context, Severity severity) {
        if (severity == null) {
            return context.getString(R.string.severity_none);
        }
        switch (severity) {
            case HIGH:
                return context.getString(R.string.severity_high);
            case MODERATE:
                return context.getString(R.string.severity_moderate);
            case LOW:
            default:
                return context.getString(R.string.severity_low);
        }
    }

    public static String shortLabel(Context context, Severity severity) {
        if (severity == null) {
            return context.getString(R.string.severity_none_short);
        }
        switch (severity) {
            case HIGH:
                return context.getString(R.string.severity_high_short);
            case MODERATE:
                return context.getString(R.string.severity_moderate_short);
            case LOW:
            default:
                return context.getString(R.string.severity_low_short);
        }
    }

    public static GradientDrawable badgeBackground(Context context, Severity severity) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(UiUtils.dp(context, 999));
        drawable.setColor(backgroundColor(context, severity));
        return drawable;
    }

    public static GradientDrawable circleBackground(Context context, Severity severity) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(backgroundColor(context, severity));
        return drawable;
    }
}
