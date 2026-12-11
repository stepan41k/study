package com.example.gymtracker.data.projection;

/**
 * Проекционный класс для подхода вместе с названием тренажёра и группой мышц.
 */
public class WorkoutSetWithEquipmentName {
    public final int setId;
    public final int equipmentId;
    public final String equipmentName;
    public final String muscleGroup;
    public final float weightKg;
    public final int reps;
    public final long dateMs;
    public final boolean isPr;
    public final String photoPath;

    public WorkoutSetWithEquipmentName(int setId,
                                        int equipmentId,
                                        String equipmentName,
                                        String muscleGroup,
                                        float weightKg,
                                        int reps,
                                        long dateMs,
                                        boolean isPr,
                                        String photoPath) {
        this.setId = setId;
        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.muscleGroup = muscleGroup;
        this.weightKg = weightKg;
        this.reps = reps;
        this.dateMs = dateMs;
        this.isPr = isPr;
        this.photoPath = photoPath;
    }
}
