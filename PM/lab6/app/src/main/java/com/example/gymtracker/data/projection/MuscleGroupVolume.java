package com.example.gymtracker.data.projection;

/**
 * Производный класс для объёма подходов по группе мышц (агрегат SQL).
 */
public class MuscleGroupVolume {
    public final String muscleGroup;
    public final float totalVolume;
    public final int setCount;

    public MuscleGroupVolume(String muscleGroup, float totalVolume, int setCount) {
        this.muscleGroup = muscleGroup;
        this.totalVolume = totalVolume;
        this.setCount = setCount;
    }
}
