package com.example.gymtracker.util;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/**
 * Доменные правила, не зависящие от Android, — проверяются юнит-тестами.
 */
public final class RetentionPolicy {
    public static final long DAY_MS = TimeUnit.DAYS.toMillis(1);

    private RetentionPolicy() {
    }

    /** Начало текущего дня по локальному часовому поясу (00:00). */
    public static long dayStart(long now) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(now);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    /** Сдвиг момента на указанное число календарных дней (учитывает переход на летнее время). */
    public static long addDays(long momentMs, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(momentMs);
        calendar.add(Calendar.DAY_OF_YEAR, days);
        return calendar.getTimeInMillis();
    }

    /** Записи с датой строго раньше этого момента считаются устаревшими. */
    public static long threshold(long now, int days) {
        return now - days * DAY_MS;
    }

    /**
     * Рекорд: вес строго больше, либо равный вес с большим числом повторений.
     */
    public static boolean isRecord(int candidateReps, float candidateWeight,
                                   Integer bestReps, Float bestWeight) {
        if (bestWeight == null || bestWeight.isNaN()) {
            return true;
        }
        if (candidateWeight > bestWeight) {
            return true;
        }
        if (candidateWeight < bestWeight) {
            return false;
        }
        return bestReps != null && candidateReps > bestReps;
    }
}
