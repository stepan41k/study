package com.example.pharma.domain;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class InteractionCheckerTest {

    @Test
    public void detectsRuleRegardlessOfSubstanceOrder() {
        ConflictRuleView rule = rule(1, 10, 20, Severity.HIGH);
        InteractionChecker checker = new InteractionChecker(
                Collections.singletonList(rule));

        RiskReport report = checker.check(Arrays.asList(
                medicine(1, "Первый", 20),
                medicine(2, "Второй", 10)));

        assertEquals(1, report.conflicts().size());
        assertEquals(Severity.HIGH, report.highestSeverity());
        assertTrue(report.conflicts().get(0).involves(1));
        assertTrue(report.conflicts().get(0).involves(2));
    }

    @Test
    public void doesNotFlagBothSubstancesInsideOneMedicine() {
        ConflictRuleView rule = rule(1, 10, 20, Severity.HIGH);
        InteractionChecker checker = new InteractionChecker(
                Collections.singletonList(rule));

        RiskReport report = checker.check(Collections.singletonList(
                medicine(1, "Комбинированный", 10, 20)));

        assertFalse(report.hasConflicts());
        assertNull(report.highestSeverity());
    }

    @Test
    public void ignoresUnrelatedMedicinesAndSubstances() {
        ConflictRuleView rule = rule(1, 10, 20, Severity.MODERATE);
        InteractionChecker checker = new InteractionChecker(
                Collections.singletonList(rule));

        RiskReport report = checker.check(Arrays.asList(
                medicine(1, "Один", 10, 99),
                medicine(2, "Другой", 98, 97),
                medicine(3, "Третий", 98)));

        assertEquals(0, report.conflicts().size());
        assertEquals(3, report.medicineCount());
    }

    @Test
    public void keepsSeveralRulesForTheSamePairAndSortsBySeverity() {
        InteractionChecker checker = new InteractionChecker(Arrays.asList(
                rule(1, 10, 20, Severity.LOW),
                rule(2, 10, 20, Severity.HIGH),
                rule(3, 10, 20, Severity.MODERATE)));

        RiskReport report = checker.check(Arrays.asList(
                medicine(1, "А", 10),
                medicine(2, "Б", 20)));

        assertEquals(3, report.conflicts().size());
        assertEquals(Severity.HIGH, report.conflicts().get(0).severity());
        assertEquals(Severity.MODERATE, report.conflicts().get(1).severity());
        assertEquals(Severity.LOW, report.conflicts().get(2).severity());
        assertEquals(1, report.count(Severity.HIGH));
        assertEquals(1, report.count(Severity.MODERATE));
        assertEquals(1, report.count(Severity.LOW));
    }

    @Test
    public void filtersReportForOneMedicine() {
        InteractionChecker checker = new InteractionChecker(Arrays.asList(
                rule(1, 10, 20, Severity.HIGH),
                rule(2, 30, 40, Severity.MODERATE)));

        RiskReport report = checker.check(Arrays.asList(
                medicine(1, "А", 10),
                medicine(2, "Б", 20),
                medicine(3, "В", 30),
                medicine(4, "Г", 40)));

        assertEquals(2, report.conflicts().size());
        assertEquals(1, report.conflictCountFor(1));
        assertEquals(1, report.conflictsFor(2).size());
        assertEquals(Severity.MODERATE, report.highestSeverityFor(3));
        assertEquals(1, report.conflictCountFor(4));
        assertEquals(0, report.conflictCountFor(99));
    }

    @Test
    public void newRuleIsPickedUpWithoutChangingAlgorithm() {
        InteractionChecker before = new InteractionChecker(Collections.emptyList());
        List<TakenMedicine> medicines = Arrays.asList(
                medicine(1, "А", 10),
                medicine(2, "Б", 20));
        assertFalse(before.check(medicines).hasConflicts());

        InteractionChecker after = new InteractionChecker(Collections.singletonList(
                rule(7, 10, 20, Severity.MODERATE)));
        RiskReport report = after.check(medicines);

        assertTrue(report.hasConflicts());
        assertEquals(Severity.MODERATE, report.highestSeverity());
    }

    private static ConflictRuleView rule(int id,
                                         int substanceA,
                                         int substanceB,
                                         Severity severity) {
        return new ConflictRuleView(
                id,
                substanceA,
                substanceB,
                severity,
                "Описание правила " + id,
                "Рекомендация " + id);
    }

    private static TakenMedicine medicine(int id, String name, int... substances) {
        Set<Integer> ids = new HashSet<>();
        for (int substance : substances) {
            ids.add(substance);
        }
        return new TakenMedicine(id, name, ids);
    }
}
