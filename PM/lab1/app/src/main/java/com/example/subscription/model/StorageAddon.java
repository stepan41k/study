package com.example.subscription.model;

import androidx.annotation.StringRes;

import com.example.subscription.R;

/** Optional storage packages that can be added to any tariff. */
public enum StorageAddon {
    NONE(R.string.storage_none, 0, 0),
    GB_50(R.string.storage_50, 50, 99),
    GB_200(R.string.storage_200, 200, 299),
    GB_1TB(R.string.storage_1tb, 1024, 999);

    @StringRes
    public final int titleRes;
    public final int gigabytes;
    public final int monthlyPrice;

    StorageAddon(@StringRes int titleRes, int gigabytes, int monthlyPrice) {
        this.titleRes = titleRes;
        this.gigabytes = gigabytes;
        this.monthlyPrice = monthlyPrice;
    }
}
