package com.example.pharma.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "medicine",
        indices = {@Index("name")})
public class Medicine {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String name;

    @NonNull
    public String form;

    @NonNull
    public String dosage;

    public long createdAt;

    public Medicine() {
        this.name = "";
        this.form = "";
        this.dosage = "";
    }

    @Ignore
    public Medicine(@NonNull String name, @NonNull String form, @NonNull String dosage) {
        this.name = name;
        this.form = form;
        this.dosage = dosage;
        this.createdAt = System.currentTimeMillis();
    }
}
