package com.example.subscription.model

enum class TariffPlan(val label: String, val shortDescription: String, val monthlyBaseRub: Int) {
    BASIC("Базовый", "Для личных задач и одного устройства", 299),
    PRO("Профи", "Для работы, проектов и облака", 599),
    FAMILY("Семейный", "До 6 профилей и общий доступ", 899);

    companion object {
        fun fromIndex(index: Int): TariffPlan = entries.getOrElse(index) { BASIC }
    }
}
