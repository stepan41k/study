package com.example.gymtracker.data.projection;

/**
 * Статистика за текущий день: суммарный объём, число подходов, максимальный вес.
 */
public class TodayStats {
    public final float totalVolume;
    public final int setCount;
    public final Float maxWeightKg;

    public TodayStats(float totalVolume, int setCount, Float maxWeightKg) {
        this.totalVolume = totalVolume;
        this.setCount = setCount;
        this.maxWeightKg = maxWeightKg;
    }
}
