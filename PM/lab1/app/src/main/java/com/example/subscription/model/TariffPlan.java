package com.example.subscription.model;

import androidx.annotation.StringRes;

import com.example.subscription.R;

/**
 * Tariff plans and their prices/limits. All price data lives in this enum,
 * so pricing is data-driven instead of a chain of if-statements.
 */
public enum TariffPlan {
    BASIC(R.string.plan_basic, 299, 1, 3, 99, 20, 10),
    STANDARD(R.string.plan_standard, 499, 3, 10, 89, 100, 15),
    PREMIUM(R.string.plan_premium, 799, 5, 25, 79, 500, 20);

    @StringRes
    public final int titleRes;
    public final int baseMonthlyPrice;
    public final int includedUsers;
    public final int maxUsers;
    public final int extraUserPrice;
    public final int includedStorageGb;
    public final int annualDiscountPercent;

    TariffPlan(@StringRes int titleRes,
               int baseMonthlyPrice,
               int includedUsers,
               int maxUsers,
               int extraUserPrice,
               int includedStorageGb,
               int annualDiscountPercent) {
        this.titleRes = titleRes;
        this.baseMonthlyPrice = baseMonthlyPrice;
        this.includedUsers = includedUsers;
        this.maxUsers = maxUsers;
        this.extraUserPrice = extraUserPrice;
        this.includedStorageGb = includedStorageGb;
        this.annualDiscountPercent = annualDiscountPercent;
    }
}
