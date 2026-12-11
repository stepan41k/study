package com.example.subscription.model;

/**
 * Result of the single price-calculation method. The UI renders this object,
 * so the displayed total can never drift away from the selected parameters.
 */
public final class PriceSummary {
    public final int monthlyTotal;
    public final int yearAtMonthlyTotal;
    public final int annualTotal;
    public final int total;
    public final int savings;
    public final float fillFraction;

    public PriceSummary(int monthlyTotal,
                        int yearAtMonthlyTotal,
                        int annualTotal,
                        int total,
                        int savings,
                        float fillFraction) {
        this.monthlyTotal = monthlyTotal;
        this.yearAtMonthlyTotal = yearAtMonthlyTotal;
        this.annualTotal = annualTotal;
        this.total = total;
        this.savings = savings;
        this.fillFraction = fillFraction;
    }
}
