package com.example.pharma.ui;

import android.content.Context;
import android.text.format.DateFormat;

import com.example.pharma.R;

import java.util.Calendar;
import java.util.Date;

/** Human-readable "today / tomorrow / date" formatting without java.time. */
public final class ScheduleFormat {
    private ScheduleFormat() {
    }

    public static String format(Context context, long timestamp) {
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestamp);

        String day;
        if (sameDay(now, target)) {
            day = context.getString(R.string.date_today);
        } else {
            now.add(Calendar.DAY_OF_YEAR, 1);
            if (sameDay(now, target)) {
                day = context.getString(R.string.date_tomorrow);
            } else {
                day = DateFormat.getDateFormat(context).format(new Date(timestamp));
            }
        }

        String time = DateFormat.getTimeFormat(context).format(new Date(timestamp));
        return context.getString(R.string.date_at, day, time);
    }

    public static String time(Context context, long timestamp) {
        return DateFormat.getTimeFormat(context).format(new Date(timestamp));
    }

    public static boolean isPast(long timestamp) {
        return timestamp < System.currentTimeMillis();
    }

    private static boolean sameDay(Calendar first, Calendar second) {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }
}
