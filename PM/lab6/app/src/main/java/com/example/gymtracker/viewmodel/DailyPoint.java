package com.example.gymtracker.viewmodel;

/**
 * Понитие одной точки графика: подпись дня (yyyy-MM-dd) и значения из SQL-агрега.
 */
public class DailyPoint {
    public final String day;
    public final float volume;
    public final int sets;

    public DailyPoint(String day, float volume, int sets) {
        this.day = day;
        this.volume = volume;
        this.sets = sets;
    }
}
