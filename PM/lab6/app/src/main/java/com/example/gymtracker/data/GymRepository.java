package com.example.gymtracker.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.gymtracker.data.dao.EquipmentDao;
import com.example.gymtracker.data.dao.WorkoutSetDao;
import com.example.gymtracker.data.entity.Equipment;
import com.example.gymtracker.data.entity.WorkoutSet;
import com.example.gymtracker.data.projection.DailyVolume;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;
import com.example.gymtracker.data.projection.ExportRow;
import com.example.gymtracker.data.projection.MuscleGroupVolume;
import com.example.gymtracker.data.projection.TodayStats;
import com.example.gymtracker.data.projection.WorkoutSetWithEquipmentName;
import com.example.gymtracker.util.PhotoStore;
import com.example.gymtracker.util.RetentionPolicy;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Единственный источник данных: DAO и LiveData используются без знания
 * SQL и потоков. Записи выполняются в фоновом исполнителе.
 */
public final class GymRepository {
    private static volatile GymRepository instance;

    public interface PrefillListener {
        void onPrefill(float weightKg, int reps);
    }

    public interface SetAddedListener {
        void onAdded(int id, boolean isPr);
    }

    public interface CsvListener {
        void onFile(File file);
    }

    public interface IntCallback {
        void accept(int value);
    }

    private static final String PREFS = "gym_prefs";
    private static final String KEY_LAST_EQUIPMENT = "last_equipment_id";

    private final Context appContext;
    private final EquipmentDao equipmentDao;
    private final WorkoutSetDao workoutSetDao;
    private final ExecutorService io = Executors.newFixedThreadPool(4);
    private final Handler mainHandler;

    private GymRepository(Context context) {
        appContext = context.getApplicationContext();
        AppDatabase database = AppDatabase.get(appContext);
        equipmentDao = database.equipmentDao();
        workoutSetDao = database.workoutSetDao();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    public static GymRepository get(Context context) {
        if (instance == null) {
            synchronized (GymRepository.class) {
                if (instance == null) {
                    instance = new GymRepository(context);
                }
            }
        }
        return instance;
    }

    // ------------------------------------------------------------------
    // LiveData-чтения
    // ------------------------------------------------------------------

    public LiveData<List<EquipmentWithMaxSet>> observeEquipment(String q, String muscleGroup) {
        String query = q == null ? "" : q.trim();
        if (!query.isEmpty()) {
            query = "%" + query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        }
        String mg = muscleGroup == null ? "" : muscleGroup.trim();
        return equipmentDao.observeEquipment(query, mg);
    }

    public LiveData<List<Equipment>> observeAllEquipment() {
        return equipmentDao.observeAll();
    }

    public LiveData<Integer> observeEquipmentCount() {
        return equipmentDao.observeCount();
    }

    public LiveData<Equipment> observeEquipmentById(int id) {
        return equipmentDao.observeById(id);
    }

    /** Синхронный список всех тренажёров (для очистки). */
    public List<Equipment> getAllEquipmentSync() {
        return equipmentDao.getAllSync();
    }

    public LiveData<List<String>> observeMuscleGroups() {
        return equipmentDao.observeMuscleGroups();
    }

    public LiveData<List<WorkoutSetWithEquipmentName>> observeHistory() {
        return workoutSetDao.observeHistory();
    }

    public LiveData<List<WorkoutSetWithEquipmentName>> observeHistoryForEquipment(int equipmentId) {
        return workoutSetDao.observeHistoryForEquipment(equipmentId);
    }

    public LiveData<List<DailyVolume>> observeDailyVolume(long fromMs) {
        return workoutSetDao.observeDailyVolume(fromMs);
    }

    /** Данные за последние 7 дней (включая сегодня). */
    public LiveData<List<DailyVolume>> observeDailyVolumeFromWeek() {
        long start = RetentionPolicy.dayStart(System.currentTimeMillis()) - 6 * RetentionPolicy.DAY_MS;
        return observeDailyVolume(start);
    }

    public LiveData<List<MuscleGroupVolume>> observeMuscleVolumes(long fromMs) {
        return workoutSetDao.observeMuscleVolumes(fromMs);
    }

    /** Объёмы по группам за последние 7 дней (для сводки «лучшая группа»). */
    public LiveData<List<MuscleGroupVolume>> observeMuscleVolumesFromWeek() {
        long start = RetentionPolicy.dayStart(System.currentTimeMillis()) - 6 * RetentionPolicy.DAY_MS;
        return observeMuscleVolumes(start);
    }

    public LiveData<TodayStats> observeTodayStats() {
        long now = System.currentTimeMillis();
        long start = RetentionPolicy.dayStart(now);
        return workoutSetDao.observeTodayStats(start, start + RetentionPolicy.DAY_MS);
    }

    public LiveData<Integer> observeTodayPrCount() {
        long now = System.currentTimeMillis();
        long start = RetentionPolicy.dayStart(now);
        return workoutSetDao.observeTodayPrCount(start, start + RetentionPolicy.DAY_MS);
    }

    // ------------------------------------------------------------------
    // Синхронные операции (для фоновых задач и UI-подготовки)
    // ------------------------------------------------------------------

    public int countEquipmentSync() {
        return equipmentDao.countSync();
    }

    public int countOldRecordsSync(long threshold) {
        return workoutSetDao.countOldSync(threshold);
    }

    public LiveData<Integer> observeOldRecordCount(int days) {
        long threshold = RetentionPolicy.threshold(System.currentTimeMillis(), days);
        return workoutSetDao.observeOldCount(threshold);
    }

    /** Удаляет записи старше порога вместе с их фотографиями. */
    public int cleanupOld(long threshold) {
        List<String> photos = new ArrayList<>(workoutSetDao.photoPathsOldSync(threshold));
        int deleted = workoutSetDao.deleteOldSync(threshold);
        for (String path : photos) {
            PhotoStore.delete(path);
        }
        return deleted;
    }

    /** Выполняет автоматическую очистку для заданного срока и сообщает результат. */
    public void cleanupNow(int days, IntCallback onDone) {
        io.execute(() -> {
            long threshold = RetentionPolicy.threshold(System.currentTimeMillis(), days);
            int deleted = cleanupOld(threshold);
            post(() -> onDone.accept(deleted));
        });
    }

    /** Полная очистка: удаляются все подходы (и их фото) и все тренажёры. */
    public void clearAll(Runnable onDone) {
        io.execute(() -> {
            List<String> photos = new ArrayList<>(workoutSetDao.photoPathsOldSync(Long.MAX_VALUE));
            int deletedSets = workoutSetDao.deleteOldSync(Long.MAX_VALUE);
            for (String path : photos) {
                PhotoStore.delete(path);
            }
            int deletedEquipment = equipmentDao.deleteAllSync();
            post(onDone);
        });
    }

    public void loadPrefill(int equipmentId, PrefillListener listener) {
        io.execute(() -> {
            WorkoutSet last = workoutSetDao.getLastSetSync(equipmentId);
            post(() -> {
                if (last == null) {
                    listener.onPrefill(0f, 0);
                } else {
                    listener.onPrefill(last.weightKg, last.reps);
                }
            });
        });
    }

    public int lastEquipmentId() {
        SharedPreferences preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return preferences.getInt(KEY_LAST_EQUIPMENT, -1);
    }

    public void setLastEquipmentId(int equipmentId) {
        SharedPreferences preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        preferences.edit().putInt(KEY_LAST_EQUIPMENT, equipmentId).apply();
    }

    // ------------------------------------------------------------------
    // Записи
    // ------------------------------------------------------------------

    public void addEquipment(String name, String muscleGroup, IntCallback onAdded) {
        io.execute(() -> {
            long id = equipmentDao.insert(new Equipment(name, muscleGroup));
            post(() -> onAdded.accept((int) id));
        });
    }

    public void updateEquipment(Equipment equipment, Runnable onUpdated) {
        io.execute(() -> {
            equipmentDao.update(equipment);
            post(onUpdated);
        });
    }

    public void deleteEquipment(int id, Runnable onDeleted) {
        io.execute(() -> {
            List<WorkoutSet> sets = new ArrayList<>(workoutSetDao.getSetsForEquipmentSync(id));
            for (WorkoutSet set : sets) {
                PhotoStore.delete(set.photoPath);
            }
            equipmentDao.deleteById(id);
            post(onDeleted);
        });
    }

    public void addSet(int equipmentId, float weight, int reps, Uri photoUri,
                       SetAddedListener listener) {
        io.execute(() -> {
            WorkoutSet best = workoutSetDao.getBestSetSync(equipmentId);
            WorkoutSet set = new WorkoutSet(equipmentId, weight, reps, System.currentTimeMillis());
            set.isPr = RetentionPolicy.isRecord(reps, weight,
                    best == null ? null : Integer.valueOf(best.reps),
                    best == null ? null : Float.valueOf(best.weightKg));
            if (photoUri != null) {
                try {
                    set.photoPath = PhotoStore.save(appContext, photoUri);
                } catch (IOException e) {
                    set.photoPath = null;
                }
            }
            long id = workoutSetDao.insert(set);
            post(() -> listener.onAdded((int) id, set.isPr));
        });
    }

    public void deleteSet(int id, Runnable onDeleted) {
        io.execute(() -> {
            WorkoutSet set = workoutSetDao.getByIdSync(id);
            if (set != null) {
                workoutSetDao.delete(set);
                PhotoStore.delete(set.photoPath);
            }
            post(onDeleted);
        });
    }

    // ------------------------------------------------------------------
    // Демо-данные и экспорт
    // ------------------------------------------------------------------

    public void seedDemo(Runnable onDone) {
        io.execute(() -> {
            if (countEquipmentSync() > 0) {
                post(onDone);
                return;
            }
            String[][] specs = {
                    {"Турник", "CHEST"},
                    {"Скамья", "BACK"},
                    {"Стойка", "LEGS"},
                    {"Жим штанги", "SHOULDERS"},
                    {"Бицепс", "ARMS"},
                    {"Планка", "CORE"}
            };
            for (String[] spec : specs) {
                long id = equipmentDao.insert(new Equipment(spec[0], spec[1]));
                seedSets((int) id, 44);
            }
            post(onDone);
        });
    }

    private void seedSets(int equipmentId, int days) {
        java.util.Random random = new java.util.Random(42);
        Float bestWeight = null;
        int bestReps = 0;
        long base = RetentionPolicy.dayStart(System.currentTimeMillis());
        for (int d = days; d >= 0; d--) {
            int count = (d < 7) ? 1 + random.nextInt(2) : 1;
            for (int i = 0; i < count; i++) {
                float weight = 40f + random.nextInt(80);
                int reps = 3 + random.nextInt(6);
                WorkoutSet set = new WorkoutSet(equipmentId, weight, reps,
                        base - d * RetentionPolicy.DAY_MS);
                set.isPr = RetentionPolicy.isRecord(reps, weight,
                        bestWeight == null ? null : Integer.valueOf(bestReps),
                        bestWeight);
                if (set.isPr) {
                    bestWeight = weight;
                    bestReps = reps;
                }
                workoutSetDao.insert(set);
            }
        }
    }

    public void exportCsv(CsvListener listener) {
        io.execute(() -> {
            try {
                List<ExportRow> rows = new ArrayList<>();
                for (ExportRow row : workoutSetDao.getExportRowsSync()) {
                    rows.add(row);
                }
                File file = writeCsv(rows);
                post(() -> listener.onFile(file));
            } catch (IOException e) {
                // no-op: caller can handle null by not receiving callback
            }
        });
    }

    private File writeCsv(List<ExportRow> rows) throws IOException {
        File dir = new File(appContext.getCacheDir(), "exports"); File file = new File(dir, "history_" + System.currentTimeMillis() + ".csv");
        File parent = file.getParentFile();
        if (!parent.exists() && !parent.mkdirs()) {
            throw new IOException("Не удалось создать директорию для CSV");
        }
        try (Writer writer = new FileWriter(file)) {
            writer.write("\uFEFFДата;Тренажёр;Группа;Вес, кг;Повторения;Объём, кг;Рекорд\r\n");
            for (ExportRow row : rows) {
                float volume = row.weightKg * row.reps;
                writer.write(String.format("%s; %s; %s; %s; %d; %s; %s\r\n",
                        formatDate(row.dateMs),
                        row.equipmentName,
                        row.muscleGroup,
                        trim(row.weightKg),
                        row.reps,
                        trim(volume),
                        row.isPr ? "да" : "нет"));
            }
        }
        return file;
    }

    private static String trim(float value) {
        return String.format("%.1f", value);
    }

    private static String formatDate(long dateMs) {
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm");
        format.setTimeZone(java.util.TimeZone.getDefault());
        return format.format(new java.util.Date(dateMs));
    }

    // ------------------------------------------------------------------
    // Вспомогательные
    // ------------------------------------------------------------------

    private void post(Runnable action) {
        if (action != null) {
            mainHandler.post(action);
        }
    }
}





