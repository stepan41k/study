package com.example.pharma.domain;

/**
 * Immutable rule snapshot used by the checker. Keeping this class free of Room
 * annotations lets the whole interaction engine be tested on a plain JVM.
 */
public final class ConflictRuleView {
    public final int id;
    public final int substanceAId;
    public final int substanceBId;
    public final Severity severity;
    public final String description;
    public final String recommendation;

    public ConflictRuleView(int id,
                            int substanceAId,
                            int substanceBId,
                            Severity severity,
                            String description,
                            String recommendation) {
        this.id = id;
        this.substanceAId = substanceAId;
        this.substanceBId = substanceBId;
        this.severity = severity;
        this.description = description;
        this.recommendation = recommendation;
    }
}
