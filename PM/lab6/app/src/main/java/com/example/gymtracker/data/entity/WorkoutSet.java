package com.example.gymtracker.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "workout_sets",
        foreignKeys = @ForeignKey(
                entity = Equipment.class,
                parentColumns = "id",
                childColumns = "equipmentId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("equipmentId"), @Index("dateMs")})
public class WorkoutSet {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int equipmentId;

    public float weightKg;

    public int reps;

    public long dateMs;

    @ColumnInfo(defaultValue = "0")
    public boolean isPr;

    public String photoPath;

    public WorkoutSet() {
    }

    public WorkoutSet(int equipmentId, float weightKg, int reps, long dateMs) {
        this.equipmentId = equipmentId;
        this.weightKg = weightKg;
        this.reps = reps;
        this.dateMs = dateMs;
    }
}
