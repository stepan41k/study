package com.example.pharma.domain;

/**
 * Risk grade of an interaction. Stored as a string in the conflict_rule table,
 * so extending the scale does not require changing the database schema.
 */
public enum Severity {
    LOW(1),
    MODERATE(2),
    HIGH(3);

    private final int rank;

    Severity(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public static Severity max(Severity first, Severity second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.rank >= second.rank ? first : second;
    }
}
