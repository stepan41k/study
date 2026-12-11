# Лабораторная №6 — Аналитические запросы, поиск и жизненный цикл данных

Вариант: **1. Трекер тренировок в зале**.

Android-приложение «Железный зал» (Java, MVVM, Room, WorkManager). Демонстрирует SQL-аналитику (агрегаты, JOIN, подзапрос, GROUP BY), поиск с `LIKE` и debounce, а также автоочистку устаревших данных с предупреждением пользователя.

## Что реализовано

- **Данные (Room, schema v1):**
  - `equipment` — тренажёр (name, muscleGroup, createdAt), индексы по `muscleGroup` и `name`.
  - `workout_sets` — подход (equipmentId FK→CASCADE, weightKg, reps, dateMs, isPr, photoPath), индексы по `equipmentId` и `dateMs`.
- **Аналитика в SQL (DAO):** `MAX/SUM/COUNT/AVG`, `LEFT JOIN`, подзапрос (повторы для максимального веса), `GROUP BY` (сводка по тренажёрам, объём по дням/группам мышц, статистика за сегодня, подсчёт PR за сегодня).
- **Проекции:** `EquipmentWithMaxSet`, `WorkoutSetWithEquipmentName`, `DailyVolume`, `MuscleGroupVolume`, `TodayStats`, `ExportRow`.
- **Поиск и фильтры:** `LIKE` по названию (параметр `%query%`) + фильтр по группе мышц (ChipGroup). Debounce 250 мс в `GymViewModel` (Handler). Пустое состояние «ничего не найдено» + сброс фильтров.
- **Жизненный цикл данных:** периодическая автоочистка (WorkManager, раз в сутки). Срок хранения настраивается (7/30/90/365 дней). Двухфазная очистка: сначала уведомление и баннер-предупреждение, удаление — на следующем запуске; кнопка «Удалить сейчас». При удалении записей удаляются связанные файлы фото (`PhotoStore`).
- **Бонусы:** собственный график `VolumeChartView` (динамика объёма за 7 дней), отметка нового PR, экспорт истории в CSV через `FileProvider`.
- **Архитектура:** MVVM (ViewModel + LiveData + Repository + ExecutorService), ViewBinding.

## Сборка

```bat
cd PM\lab6
set JAVA_HOME=D:\AndroidStudio\jbr
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:test
```

Артефакт: `app/build/outputs/apk/debug/app-debug.apk`.

## Структура

- `data/entity` — `Equipment`, `WorkoutSet`, `MuscleGroup`
- `data/dao` — `EquipmentDao`, `WorkoutSetDao` (SQL-агрегаты/поиск)
- `data/projection` — проекционные классы
- `data` — `AppDatabase`, `GymRepository`
- `viewmodel` — `GymViewModel`, `Dashboard`, `DailyPoint`
- `ui` — `VolumeChartView`, адаптеры
- `cleanup` — `CleanupSettings`, `CleanupScheduler`, `CleanupWorker`
- `notifications` — `NotificationHelper`
- `util` — `RetentionPolicy`, `PhotoStore`, `UiFormat`
