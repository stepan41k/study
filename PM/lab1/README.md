# Лабораторная работа №1. Конфигуратор подписки (вариант 3)

Android-приложение на Java, которое настраивает подписку на сервис: тарифный план,
период оплаты, число пользователей и дополнительное хранилище. Итоговая стоимость
пересчитывается сразу, второй экран подтверждает заказ и возвращает результат.

## Что реализовано

- **ViewModel + LiveData** — единый источник состояния `OrderState`; Activity только
  отображает его.
- **Единая точка расчёта цены** — `OrderViewModel.price(OrderState)`.
- **Собственный View на Canvas** — `TariffMeterView`: кольцевой индикатор заполнения
  тарифа и шкала экономии при годовой оплате. Собственные атрибуты в `attrs.xml`
  читаются через `TypedArray`; `onMeasure` учитывает `MeasureSpec`; `onDraw` не
  создаёт объектов.
- **Навигация с результатом** — `ActivityResultContracts.StartActivityForResult`;
  `ConfirmActivity` возвращает `orderId` через `setResult(RESULT_OK, data)`.
- **Material UI** — Material 3, `MaterialButtonToggleGroup`, `ChipGroup`,
  `MaterialCardView`, `Snackbar` с действием «Отменить».
- **Адаптив** — `layout-sw600dp` с двухколоночным макетом, размеры в `dp`/`sp`,
  кликабельные зоны не меньше `48dp`, прокрутка контента и закреплённая нижняя панель.
- **Сохранение состояния** — при повороте состояние живёт в ViewModel.

### Бонусы

- **+1 анимация** — плавное изменение кольца и полос через `ValueAnimator`.
- **+1 касания** — тап по полосе «12 месяцев» / «Год» на собственной шкале
  переключает период оплаты и подсвечивает выбранную полосу, с состоянием нажатия.

## Скриншоты

| Экран | Файл |
| --- | --- |
| Конфигуратор (по умолчанию) | `docs/screenshots/01_main_default.png` |
| Конфигуратор (настроен) | `docs/screenshots/02_main_configured.png` |
| Подтверждение заказа | `docs/screenshots/03_confirm.png` |
| Планшетная вёрстка (`sw600dp`) | `docs/screenshots/04_tablet.png` |
| Крупный системный шрифт (150 %) | `docs/screenshots/05_font_scale_150.png` |

## Требования

- Android Studio 2026.2.1 (или новее), JDK 17.
- Android SDK Platform 35, Build-Tools 36.0.
- Gradle 9.6 (подтянется wrapper-ом), AGP 9.5.3.

## Как открыть и собрать

1. Открыть в Android Studio папку `PM/lab1` (File → Open).
2. Убедиться, что в `local.properties` указан путь к SDK:
   `sdk.dir=D\:/Programs/Android/Sdk` (замените на свой путь).
3. Сборка из терминала:

   ```bat
   set JAVA_HOME=D:\AndroidStudio\jbr
   gradlew.bat :app:assembleDebug
   ```

4. Установка на устройство/эмулятор:

   ```bat
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   adb shell am start -n com.example.subscription/.MainActivity
   ```

## Структура проекта

```text
app/src/main/java/com/example/subscription/
├── MainActivity.java            # экран конфигуратора, подписка на LiveData
├── ConfirmActivity.java         # подтверждение, возврат orderId
├── model/
│   ├── TariffPlan.java          # тарифы, цены и лимиты
│   ├── PaymentTerm.java         # месяц / год
│   ├── StorageAddon.java        # пакеты хранилища
│   ├── OrderState.java          # неизменяемое состояние экрана
│   └── PriceSummary.java        # результат расчёта
├── viewmodel/
│   └── OrderViewModel.java      # состояние + единственный расчёт цены
└── view/
    └── TariffMeterView.java     # собственный View: Canvas, touch, анимация
```

## Как проверить сценарий

1. Выбрать тариф, период, число пользователей и хранилище — итог внизу меняется сразу.
2. Нажать «Оформить» — откроется экран подтверждения с параметрами и суммой.
3. Нажать «Подтвердить оформление» — вернётcя конфигуратор, появится `Snackbar`
   «Подписка №… оформлена» с действием «Отменить».
4. Повернуть экран — выбранные параметры сохраняются.
5. Нажать «Отменить» в `Snackbar` — заказ помечается отменённым.

Пояснительная записка по разделу 8 — в файле [`ОТЧЁТ.md`](ОТЧЁТ.md).
