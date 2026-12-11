package com.example.subscription.model;

import androidx.annotation.StringRes;

import com.example.subscription.R;

/** Payment period of the subscription. */
public enum PaymentTerm {
    MONTHLY(R.string.term_monthly, 1),
    YEARLY(R.string.term_yearly, 12);

    @StringRes
    public final int titleRes;
    public final int months;

    PaymentTerm(@StringRes int titleRes, int months) {
        this.titleRes = titleRes;
        this.months = months;
    }
}
