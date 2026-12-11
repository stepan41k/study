package com.example.gymtracker.data.projection;

/**
 * Проекционный класс для результата выборки «тренажёр + его статистика».
 * Существует только для приёма данных из SQL и не соответствует таблице.
 */
public class EquipmentWithMaxSet {
    public final int equipmentId;
    public final String name;
    public final String muscleGroup;
    public final Float maxWeightKg;
    public final Integer maxWeightReps;
    public final int setCount;
    public final float totalVolume;
    public final Float avgWeightKg;
    public final Long lastTrainedMs;

    public EquipmentWithMaxSet(int equipmentId,
                               String name,
                               String muscleGroup,
                               Float maxWeightKg,
                               Integer maxWeightReps,
                               int setCount,
                               float totalVolume,
                               Float avgWeightKg,
                               Long lastTrainedMs) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.maxWeightKg = maxWeightKg;
        this.maxWeightReps = maxWeightReps;
        this.setCount = setCount;
        this.totalVolume = totalVolume;
        this.avgWeightKg = avgWeightKg;
        this.lastTrainedMs = lastTrainedMs;
    }
}
