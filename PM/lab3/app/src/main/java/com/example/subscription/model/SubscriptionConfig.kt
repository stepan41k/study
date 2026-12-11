package com.example.subscription.model

data class SubscriptionConfig(
    val plan: TariffPlan = TariffPlan.BASIC,
    val storageGb: Int = 50,
    val term: PaymentTerm = PaymentTerm.MONTH,
    val familyProfiles: Int = 1,
    val promoEnabled: Boolean = false
) {
    fun basePriceRub(): Int = plan.monthlyBaseRub * term.months

    fun storagePriceRub(): Int {
        val free = if (plan == TariffPlan.FAMILY) 100 else 50
        val extra = (storageGb - free).coerceAtLeast(0)
        val per10GbPerMonth = 30
        return (extra / 10) * per10GbPerMonth * term.months
    }

    fun familyPriceRub(): Int {
        if (plan != TariffPlan.FAMILY) return 0
        val extraProfiles = (familyProfiles - 1).coerceAtLeast(0)
        return extraProfiles * 79 * term.months
    }

    fun discountRub(): Int {
        val subtotal = basePriceRub() + storagePriceRub() + familyPriceRub()
        val termDiscount = subtotal * term.discountPercent / 100
        val promoDiscount = if (promoEnabled) subtotal * 10 / 100 else 0
        return termDiscount + promoDiscount
    }

    fun totalRub(): Int =
        (basePriceRub() + storagePriceRub() + familyPriceRub() - discountRub()).coerceAtLeast(0)

    fun summaryLine(): String =
        "${plan.label} · ${storageGb} ГБ · ${term.label}"
}
