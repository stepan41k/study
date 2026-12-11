package com.example.subscription.model

enum class PaymentTerm(val label: String, val months: Int, val discountPercent: Int) {
    MONTH("1 месяц", 1, 0),
    QUARTER("3 месяца", 3, 5),
    YEAR("12 месяцев", 12, 15);

    companion object {
        fun fromIndex(index: Int): PaymentTerm = entries.getOrElse(index) { MONTH }
    }
}
