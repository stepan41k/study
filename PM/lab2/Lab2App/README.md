# Лабораторная №2 — Формы, валидация, хранение, календарь

Android-приложение (Kotlin, Material 3) по варианту **«Оформление заказа в службу доставки еды»**.

## Что реализовано

- Форма заказа: имя, телефон, адрес, комментарий курьеру, промокод, способ оплаты, дата/время доставки.
- Валидация полей:
  - обязательные поля (имя, адрес, дата/время, способ оплаты);
  - проверка телефона через `android.util.Patterns.PHONE`;
  - ошибки показываются через `TextInputLayout.setError`;
  - ошибки снимаются при вводе (`doAfterTextChanged`).
- Выбор даты и времени через `MaterialDatePicker` + `MaterialTimePicker` (нельзя выбрать прошлое).
- Сохранение черновика в **DataStore Preferences** (`preferencesDataStore`) и восстановление при запуске.
- Подтверждение заказа через `MaterialAlertDialogBuilder`.
- Runtime-разрешение `POST_NOTIFICATIONS` (Android 13+) через `ActivityResultContracts.RequestPermission()` с обработкой отказа.
- Добавление события в календарь через `Intent.ACTION_INSERT` + `CalendarContract.Events` с проверкой `resolveActivity()`.
- Кнопка очистки формы и черновика.

## Как открыть

1. Открыть папку `Lab2App` в Android Studio (New -> Open).
2. Дождаться Gradle Sync.
3. Запустить на эмуляторе/устройстве (minSdk 24).

## Конфигурация (как в lab1)

- AGP: `9.4.0`
- Gradle: `9.6.0`
- Kotlin: `2.1.0`
- compileSdk/targetSdk: `35`, minSdk: `24`
- Java: `17`

## Структура

- `app/src/main/java/com/example/lab2app/MainActivity.kt` — логика экрана.
- `app/src/main/res/layout/activity_main.xml` — разметка формы.
- `app/src/main/res/values/strings.xml` — строки/сообщения об ошибках.
- `app/src/main/AndroidManifest.xml` — разрешение и регистрация Activity.

## Примечания

- Для демонстрации runtime-разрешения используется `POST_NOTIFICATIONS` (актуально для Android 13+). На более старых версиях запрос не требуется.
- Календарное событие создаётся через системное приложение календаря (без прямой записи в провайдер), поэтому не требует опасных calendar-permissions.
