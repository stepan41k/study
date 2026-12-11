package com.example.pharma.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "substance",
        indices = {@Index(value = "name", unique = true)})
public class Substance {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String name;

    public Substance() {
        this.name = "";
    }

    @Ignore
    public Substance(@NonNull String name) {
        this.name = name;
    }
}
