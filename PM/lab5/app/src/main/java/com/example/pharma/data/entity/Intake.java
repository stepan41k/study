package com.example.pharma.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A scheduled dose. Deleting a medicine cascades to its intakes: a dose without
 * a medicine has no meaning.
 */
@Entity(
        tableName = "intake",
        foreignKeys = @ForeignKey(
                entity = Medicine.class,
                parentColumns = "id",
                childColumns = "medicineId",
                onDelete = ForeignKey.CASCADE),
        indices = {
                @Index("medicineId"),
                @Index("scheduledAt"),
                @Index({"medicineId", "scheduledAt"})
        })
public class Intake {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int medicineId;

    public long scheduledAt;

    @NonNull
    public IntakeStatus status;

    public long takenAt;

    @NonNull
    public String dose;

    public Intake() {
        this.status = IntakeStatus.PLANNED;
        this.dose = "";
    }

    @Ignore
    public Intake(int medicineId, long scheduledAt, @NonNull String dose) {
        this.medicineId = medicineId;
        this.scheduledAt = scheduledAt;
        this.dose = dose;
        this.status = IntakeStatus.PLANNED;
    }
}
