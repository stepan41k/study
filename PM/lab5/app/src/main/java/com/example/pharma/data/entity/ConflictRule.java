package com.example.pharma.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.example.pharma.domain.Severity;

/**
 * Rules are stored as rows, not as branches in code. Adding a new interaction
 * is a matter of inserting one record; the algorithm stays untouched.
 */
@Entity(
        tableName = "conflict_rule",
        foreignKeys = {
                @ForeignKey(
                        entity = Substance.class,
                        parentColumns = "id",
                        childColumns = "substanceAId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(
                        entity = Substance.class,
                        parentColumns = "id",
                        childColumns = "substanceBId",
                        onDelete = ForeignKey.CASCADE)
        },
        indices = {
                @Index(value = {"substanceAId", "substanceBId"}, unique = true),
                @Index("substanceBId")
        })
public class ConflictRule {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int substanceAId;
    public int substanceBId;

    @NonNull
    public Severity severity;

    @NonNull
    public String description;

    @NonNull
    public String recommendation;

    public long createdAt;

    public ConflictRule() {
        this.severity = Severity.LOW;
        this.description = "";
        this.recommendation = "";
    }

    @Ignore
    public ConflictRule(int substanceAId,
                        int substanceBId,
                        @NonNull Severity severity,
                        @NonNull String description,
                        @NonNull String recommendation) {
        this.substanceAId = substanceAId;
        this.substanceBId = substanceBId;
        this.severity = severity;
        this.description = description;
        this.recommendation = recommendation;
        this.createdAt = System.currentTimeMillis();
    }
}
