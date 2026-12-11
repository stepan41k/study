package com.example.pharma.domain;

import java.util.Objects;

/** A concrete detected interaction between two different medicines. */
public final class Conflict {
    private final ConflictRuleView rule;
    private final int medicineAId;
    private final int medicineBId;
    private final String medicineAName;
    private final String medicineBName;

    public Conflict(ConflictRuleView rule,
                    int medicineAId,
                    String medicineAName,
                    int medicineBId,
                    String medicineBName) {
        this.rule = rule;
        this.medicineAId = medicineAId;
        this.medicineBId = medicineBId;
        this.medicineAName = medicineAName;
        this.medicineBName = medicineBName;
    }

    public ConflictRuleView rule() {
        return rule;
    }

    public Severity severity() {
        return rule.severity;
    }

    public int medicineAId() {
        return medicineAId;
    }

    public int medicineBId() {
        return medicineBId;
    }

    public String medicineAName() {
        return medicineAName;
    }

    public String medicineBName() {
        return medicineBName;
    }

    public boolean involves(int medicineId) {
        return medicineAId == medicineId || medicineBId == medicineId;
    }

    public String pairKey() {
        int low = Math.min(medicineAId, medicineBId);
        int high = Math.max(medicineAId, medicineBId);
        return low + ":" + high;
    }

    /**
     * A rule only describes substances. The same rule may be reported once per
     * pair of medicines, so identity includes both the rule and the pair.
     */
    public String identityKey() {
        return rule.id + "|" + pairKey();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Conflict)) {
            return false;
        }
        Conflict conflict = (Conflict) other;
        return rule.id == conflict.rule.id && pairKey().equals(conflict.pairKey());
    }

    @Override
    public int hashCode() {
        return Objects.hash(rule.id, pairKey());
    }
}
