package com.example.gymtracker.viewmodel;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.gymtracker.cleanup.CleanupScheduler;
import com.example.gymtracker.cleanup.CleanupSettings;
import com.example.gymtracker.data.GymRepository;
import com.example.gymtracker.data.entity.Equipment;
import com.example.gymtracker.data.projection.DailyVolume;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;
import com.example.gymtracker.data.projection.MuscleGroupVolume;
import com.example.gymtracker.data.projection.TodayStats;
import com.example.gymtracker.util.RetentionPolicy;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import android.net.Uri;

/**
 * Состояние экрана: поиск (с debounce), фильтр по группе, сводка.
 */
public class GymViewModel extends AndroidViewModel {
    private final GymRepository repository;

    private final MediatorLiveData<Dashboard> dashboard = new MediatorLiveData<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pendingSearch;
    private String pendingSearchText = "";
    private String currentQuery = "";
    private String currentMuscle = "";

    private List<EquipmentWithMaxSet> latestEquipmentList = new ArrayList<>();
    private boolean dataReady;
    private TodayStats today;
    private int todayPrCount;
    private List<DailyVolume> dailyRows = new ArrayList<>();
    private List<MuscleGroupVolume> groupRows = new ArrayList<>();

    private LiveData<TodayStats> todaySource;
    private LiveData<Integer> prSource;
    private LiveData<List<DailyVolume>> dailySource;
    private LiveData<List<MuscleGroupVolume>> groupSource;

    private final MutableLiveData<QueryState> state =
            new MutableLiveData<>(new QueryState("", ""));

    public static final class QueryState {
        public final String query;
        public final String muscleGroup;

        public QueryState(String query, String muscleGroup) {
            this.query = query;
            this.muscleGroup = muscleGroup;
        }
    }

    public GymViewModel(@NonNull Application application) {
        super(application);
        repository = GymRepository.get(application);

        pendingSearch = () -> {
            currentQuery = pendingSearchText;
            state.setValue(new QueryState(currentQuery, currentMuscle));
        };

        attachDashboardSources();
        recompute();
    }

    /** Пересоздаёт окна «сегодня» и «7 дней» (например, после смены суток). */
    public void refreshTimeWindows() {
        detachDashboardSources();
        attachDashboardSources();
    }

    private void attachDashboardSources() {
        todaySource = repository.observeTodayStats();
        dashboard.addSource(todaySource, value -> {
            this.today = value;
            this.dataReady = true;
            recompute();
        });
        prSource = repository.observeTodayPrCount();
        dashboard.addSource(prSource, value -> {
            this.todayPrCount = value == null ? 0 : value;
            recompute();
        });
        dailySource = repository.observeDailyVolumeFromWeek();
        dashboard.addSource(dailySource, value -> {
            this.dailyRows = value == null ? new ArrayList<DailyVolume>() : value;
            recompute();
        });
        groupSource = repository.observeMuscleVolumesFromWeek();
        dashboard.addSource(groupSource, value -> {
            this.groupRows = value == null ? new ArrayList<MuscleGroupVolume>() : value;
            recompute();
        });
    }

    private void detachDashboardSources() {
        if (todaySource != null) dashboard.removeSource(todaySource);
        if (prSource != null) dashboard.removeSource(prSource);
        if (dailySource != null) dashboard.removeSource(dailySource);
        if (groupSource != null) dashboard.removeSource(groupSource);
    }

    public LiveData<List<EquipmentWithMaxSet>> getEquipmentList() {
        return Transformations.switchMap(state, s -> repository.observeEquipment(s.query, s.muscleGroup));
    }

    public LiveData<List<String>> getMuscleGroups() {
        return repository.observeMuscleGroups();
    }

    public LiveData<Integer> getEquipmentCount() {
        return repository.observeEquipmentCount();
    }

    public LiveData<Integer> getOldRecordCount(int days) {
        return repository.observeOldRecordCount(days);
    }

    public LiveData<Equipment> getEquipmentById(int id) {
        return repository.observeEquipmentById(id);
    }

    public LiveData<Dashboard> getDashboard() {
        return dashboard;
    }

    /** Ввод строки поиска подавляется: запрос уходит только после паузы. */
    public void setSearchQuery(String raw) {
        pendingSearchText = raw;
        handler.removeCallbacks(pendingSearch);
        handler.postDelayed(pendingSearch, 250);
    }

    public void setMuscleFilter(String muscleGroup) {
        currentMuscle = muscleGroup;
        state.setValue(new QueryState(currentQuery, muscleGroup));
    }

    // ------------------------------------------------------------------
    // Передача операций из ViewModel в репозиторий
    // ------------------------------------------------------------------

    public void addEquipment(String name, String muscleGroup, GymRepository.IntCallback onAdded) {
        repository.addEquipment(name, muscleGroup, onAdded);
    }

    public void updateEquipment(Equipment equipment, Runnable onUpdated) {
        repository.updateEquipment(equipment, onUpdated);
    }

    public void deleteEquipment(int id, Runnable onDeleted) {
        repository.deleteEquipment(id, onDeleted);
    }

    public void addSet(int equipmentId, float weight, int reps, Uri photoUri,
                       GymRepository.SetAddedListener listener) {
        repository.addSet(equipmentId, weight, reps, photoUri, listener);
    }

    public void deleteSet(int id, Runnable onDeleted) {
        repository.deleteSet(id, onDeleted);
    }

    public void loadPrefill(int equipmentId, GymRepository.PrefillListener listener) {
        repository.loadPrefill(equipmentId, listener);
    }

    public void seedDemo(Runnable onDone) {
        repository.seedDemo(onDone);
    }

    public void setLastEquipment(int id) {
        repository.setLastEquipmentId(id);
    }

    public void setRetentionDays(int days) {
        CleanupSettings.get(getApplication()).setRetentionDays(days);
        CleanupScheduler.schedule(getApplication());
    }

    public void cleanupNow(int days, GymRepository.IntCallback onDone) {
        repository.cleanupNow(days, onDone);
    }

    public void clearAll(Runnable onDone) {
        repository.clearAll(onDone);
    }

    public void exportCsv(GymRepository.CsvListener listener) {
        repository.exportCsv(listener);
    }

    public GymRepository getRepository() {
        return repository;
    }

    // ------------------------------------------------------------------
    // Сводка
    // ------------------------------------------------------------------

    private void recompute() {
        if (!dataReady || today == null) {
            return;
        }
        List<DailyPoint> points = buildDailyPoints();
        MuscleGroupVolume top = groupRows.isEmpty() ? null : groupRows.get(0);
        dashboard.setValue(new Dashboard(today, todayPrCount, points, top));
    }

    private List<DailyPoint> buildDailyPoints() {
        Map<String, DailyVolume> byDay = new HashMap<>();
        for (DailyVolume volume : dailyRows) {
            byDay.put(volume.day, volume);
        }
        List<DailyPoint> points = new ArrayList<>();
        long todayStart = RetentionPolicy.dayStart(System.currentTimeMillis());
        for (int i = 6; i >= 0; i--) {
            long dayMs = RetentionPolicy.addDays(todayStart, -i);
            String label = dayLabel(dayMs);
            DailyVolume volume = byDay.get(label);
            if (volume == null) {
                points.add(new DailyPoint(label, 0f, 0));
            } else {
                points.add(new DailyPoint(label, volume.totalVolume, volume.setCount));
            }
        }
        return points;
    }

    private static String dayLabel(long dayMs) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        return format.format(new java.util.Date(dayMs));
    }
}


