package com.example.gymtracker.viewmodel;

import com.example.gymtracker.data.projection.MuscleGroupVolume;
import com.example.gymtracker.data.projection.TodayStats;

import java.util.List;

/**
 * Сводка для главного экрана: статистика сегодня, динамика по дням и лучшая группа.
 */
public class Dashboard {
    public final TodayStats today;
    public final int todayPrCount;
    public final List<DailyPoint> daily;
    public final MuscleGroupVolume topGroup;

    public Dashboard(TodayStats today,
                     int todayPrCount,
                     List<DailyPoint> daily,
                     MuscleGroupVolume topGroup) {
        this.today = today;
        this.todayPrCount = todayPrCount;
        this.daily = daily;
        this.topGroup = topGroup;
    }
}
