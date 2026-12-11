# Лабораторная работа №3 — Jetpack Compose: дизайн и темы

Android-приложение на **Kotlin + Jetpack Compose (Material 3)**: конфигуратор подписки с собственной темой, светлой/тёмной схемой, состояниями экрана и адаптивной компоновкой.

## Что реализовано

- **Собственная тема** (`ui/theme/`): `Color.kt`, `Type.kt`, `Theme.kt` — светлая и тёмная `colorScheme`, типографика, скругления.
- **MaterialTheme** используется во всех компонентах (без захардкоженных цветов в UI).
- **Состояния экрана**: загрузка (индикатор), пустое состояние с действием, контент.
- **Переиспользуемые @Composable**: `SectionCard`, `PlanSelector`, `SummaryCard`, `PriceRow`, `StatusBanner` и др. Состояние вынесено наверх (state hoisting).
- **@Preview** для светлой/тёмной темы, пустого состояния и планшетной ширины.
- **Адаптивность**: при `WindowWidthSizeClass.Expanded` параметры и итог отображаются в две колонки (`Row`), на компактной ширине — в одну колонку (`Column`).
- **Анимация перехода**: `AnimatedVisibility` для блока семейных профилей и баннера подтверждения; `animateColorAsState` для выбора тарифа.

## Экран (вариант)

Экран «Конфигуратор подписки» (по смыслу близок к варианту 2 из задания): выбор тарифа, срока оплаты, объёма хранилища (слайдер), доп. профилей для семейного тарифа, промокод; карточка итога с расчётом цены. Подходит под требования: базовый экран, экран деталей/итога, состояния загрузки/пустое/контент.

## Среда и зависимости

Версии совпадают с `../lab1` (AGP/Gradle/SDK/Java), поверх добавлен Compose:

- AGP `9.4.0`, Gradle `9.6.0`, compileSdk/targetSdk `35`, minSdk `24`, Java `17`
- Kotlin `2.0.21` + Compose compiler plugin
- Compose BOM `2024.10.01`, Material 3, `material3-window-size-class`, `activity-compose`

## Сборка

```bash
./gradlew assembleDebug
```

## Структура

- `app/src/main/java/com/example/subscription/model/` — модель (тариф, срок, расчёт цены)
- `app/src/main/java/com/example/subscription/ui/theme/` — тема
- `app/src/main/java/com/example/subscription/MainActivity.kt` — UI и экраны
