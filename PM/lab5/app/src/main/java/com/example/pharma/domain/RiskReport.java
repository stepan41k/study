package com.example.pharma.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Result of the interaction check: all conflicts plus the highest risk grade. */
public final class RiskReport {
    private final List<Conflict> conflicts;
    private final int medicineCount;

    public RiskReport(List<Conflict> conflicts, int medicineCount) {
        this.conflicts = Collections.unmodifiableList(new ArrayList<>(conflicts));
        this.medicineCount = medicineCount;
    }

    public static RiskReport empty() {
        return new RiskReport(Collections.emptyList(), 0);
    }

    public List<Conflict> conflicts() {
        return conflicts;
    }

    public int medicineCount() {
        return medicineCount;
    }

    public boolean hasConflicts() {
        return !conflicts.isEmpty();
    }

    public Severity highestSeverity() {
        Severity highest = null;
        for (Conflict conflict : conflicts) {
            highest = Severity.max(highest, conflict.severity());
        }
        return highest;
    }

    public int count(Severity severity) {
        int count = 0;
        for (Conflict conflict : conflicts) {
            if (conflict.severity() == severity) {
                count++;
            }
        }
        return count;
    }

    public List<Conflict> conflictsFor(int medicineId) {
        List<Conflict> result = new ArrayList<>();
        for (Conflict conflict : conflicts) {
            if (conflict.involves(medicineId)) {
                result.add(conflict);
            }
        }
        return result;
    }

    public Severity highestSeverityFor(int medicineId) {
        Severity highest = null;
        for (Conflict conflict : conflicts) {
            if (conflict.involves(medicineId)) {
                highest = Severity.max(highest, conflict.severity());
            }
        }
        return highest;
    }

    public int conflictCountFor(int medicineId) {
        int count = 0;
        for (Conflict conflict : conflicts) {
            if (conflict.involves(medicineId)) {
                count++;
            }
        }
        return count;
    }
}
