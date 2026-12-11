package com.example.pharma.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure business logic. It receives the rules from the database as data and the
 * medicines as an abstract snapshot, so it can be covered by plain JUnit tests.
 */
public final class InteractionChecker {
    private final List<ConflictRuleView> rules;

    public InteractionChecker(List<ConflictRuleView> rules) {
        this.rules = Collections.unmodifiableList(new ArrayList<>(rules));
    }

    public RiskReport check(List<TakenMedicine> medicines) {
        List<Conflict> found = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < medicines.size(); i++) {
            for (int j = i + 1; j < medicines.size(); j++) {
                TakenMedicine first = medicines.get(i);
                TakenMedicine second = medicines.get(j);
                if (first.id == second.id) {
                    continue;
                }

                for (ConflictRuleView rule : rules) {
                    boolean direct = first.containsSubstance(rule.substanceAId)
                            && second.containsSubstance(rule.substanceBId);
                    boolean reversed = first.containsSubstance(rule.substanceBId)
                            && second.containsSubstance(rule.substanceAId);
                    if (!direct && !reversed) {
                        continue;
                    }

                    Conflict conflict = new Conflict(
                            rule,
                            first.id,
                            first.name,
                            second.id,
                            second.name);
                    if (seen.add(conflict.identityKey())) {
                        found.add(conflict);
                    }
                }
            }
        }

        found.sort(Comparator
                .comparingInt((Conflict c) -> -c.severity().rank())
                .thenComparing(Conflict::medicineAName)
                .thenComparing(Conflict::medicineBName));
        return new RiskReport(found, medicines.size());
    }
}
