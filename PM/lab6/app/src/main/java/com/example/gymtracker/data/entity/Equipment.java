package com.example.gymtracker.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "equipment", indices = {
        @Index(value = "muscleGroup"),
        @Index(value = "name")
})
public class Equipment {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String name;

    @NonNull
    public String muscleGroup;

    public long createdAt;

    public Equipment() {
    }

    public Equipment(String name, String muscleGroup) {
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.createdAt = System.currentTimeMillis();
    }
}
