package com.example.gymtracker.data.projection;

/**
 * Производный класс для одной дневной группы объёма (агрегат SQL).
 */
public class DailyVolume {
    public final String day;
    public final float totalVolume;
    public final int setCount;
    public final Float maxWeightKg;

    public DailyVolume(String day, float totalVolume, int setCount, Float maxWeightKg) {
        this.day = day;
        this.totalVolume = totalVolume;
        this.setCount = setCount;
        this.maxWeightKg = maxWeightKg;
    }
}
