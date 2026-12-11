package com.example.gymtracker.data.entity;

import java.util.ArrayList;
import java.util.List;

/** Группы мышц для тренажёров. */
public enum MuscleGroup {
    CHEST("CHEST", "Грудь"),
    BACK("BACK", "Спина"),
    LEGS("LEGS", "Ноги"),
    SHOULDERS("SHOULDERS", "Плечи"),
    ARMS("ARMS", "Руки"),
    CORE("CORE", "Пресс");

    public final String code;
    public final String title;

    MuscleGroup(String code, String title) {
        this.code = code;
        this.title = title;
    }

    public static MuscleGroup fromCode(String code) {
        for (MuscleGroup group : values()) {
            if (group.code.equals(code)) {
                return group;
            }
        }
        return null;
    }

    public static List<MuscleGroup> all() {
        List<MuscleGroup> result = new ArrayList<>();
        for (MuscleGroup group : values()) {
            result.add(group);
        }
        return result;
    }
}
