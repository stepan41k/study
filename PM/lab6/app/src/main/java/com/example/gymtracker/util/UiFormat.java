package com.example.gymtracker.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Форматирование чисел и дат для отображения на экранах.
 */
public final class UiFormat {
    private UiFormat() {
    }

    public static String volume(float kg) {
        return String.format(Locale.getDefault(), "%,.1f", kg) + " кг";
    }

    public static String reps(int count) {
        if (count == 1) {
            return "1 подход";
        }
        if (count < 5) {
            return count + " подхода";
        }
        return count + " подходов";
    }

    /** «Сегодня», «Вчера» или «dd.MM». */
    public static String date(long dateMs) {
        long now = System.currentTimeMillis();
        long dayStart = RetentionPolicy.dayStart(now);
        if (dateMs >= dayStart) {
            return "Сегодня";
        }
        if (dateMs >= RetentionPolicy.addDays(dayStart, -1)) {
            return "Вчера";
        }
        SimpleDateFormat format = new SimpleDateFormat("dd.MM");
        format.setTimeZone(TimeZone.getDefault());
        return format.format(new Date(dateMs));
    }

    /** Полная дата и время «dd.MM.yyyy HH:mm». */
    public static String dateTime(long dateMs) {
        SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        format.setTimeZone(TimeZone.getDefault());
        return format.format(new Date(dateMs));
    }

    /** Короткое название дня по «yyyy-MM-dd»: пн, вт, … */
    public static String dayShort(String day) {
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat output = new SimpleDateFormat("EEE");
            output.setTimeZone(TimeZone.getDefault());
            return output.format(input.parse(day));
        } catch (ParseException e) {
            return day;
        }
    }
}
