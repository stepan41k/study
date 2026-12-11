package com.example.pharma.domain;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * View of a medicine that is enough for interaction checking. The domain layer
 * deliberately does not know about Room entities, cursors or Android classes.
 */
public final class TakenMedicine {
    public final int id;
    public final String name;
    public final Set<Integer> substanceIds;

    public TakenMedicine(int id, String name, Set<Integer> substanceIds) {
        this.id = id;
        this.name = name;
        this.substanceIds = Collections.unmodifiableSet(new HashSet<>(substanceIds));
    }

    public boolean containsSubstance(int substanceId) {
        return substanceIds.contains(substanceId);
    }
}
