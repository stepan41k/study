package com.example.pharma.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Junction table "medicine contains substance". Both columns are part of the
 * primary key, so duplicates are impossible; substanceId is indexed separately
 * because the lookup goes in that direction too.
 */
@Entity(
        tableName = "medicine_substance",
        primaryKeys = {"medicineId", "substanceId"},
        foreignKeys = {
                @ForeignKey(
                        entity = Medicine.class,
                        parentColumns = "id",
                        childColumns = "medicineId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(
                        entity = Substance.class,
                        parentColumns = "id",
                        childColumns = "substanceId",
                        onDelete = ForeignKey.RESTRICT)
        },
        indices = {@Index("substanceId")})
public class MedicineSubstance {
    public int medicineId;
    public int substanceId;

    public MedicineSubstance(int medicineId, int substanceId) {
        this.medicineId = medicineId;
        this.substanceId = substanceId;
    }
}
