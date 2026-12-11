package com.example.pharma.data;

import androidx.room.TypeConverter;

import com.example.pharma.data.entity.IntakeStatus;
import com.example.pharma.domain.Severity;

public final class Converters {
    @TypeConverter
    public static Severity toSeverity(String value) {
        return value == null ? null : Severity.valueOf(value);
    }

    @TypeConverter
    public static String fromSeverity(Severity value) {
        return value == null ? null : value.name();
    }

    @TypeConverter
    public static IntakeStatus toIntakeStatus(String value) {
        return value == null ? null : IntakeStatus.valueOf(value);
    }

    @TypeConverter
    public static String fromIntakeStatus(IntakeStatus value) {
        return value == null ? null : value.name();
    }
}
