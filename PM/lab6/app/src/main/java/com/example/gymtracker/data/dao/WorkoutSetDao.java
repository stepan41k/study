package com.example.gymtracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.gymtracker.data.entity.WorkoutSet;
import com.example.gymtracker.data.projection.DailyVolume;
import com.example.gymtracker.data.projection.ExportRow;
import com.example.gymtracker.data.projection.MuscleGroupVolume;
import com.example.gymtracker.data.projection.TodayStats;
import com.example.gymtracker.data.projection.WorkoutSetWithEquipmentName;

import java.util.List;

@Dao
public interface WorkoutSetDao {

    @Insert
    long insert(WorkoutSet set);

    @Update
    void update(WorkoutSet set);

    @Delete
    void delete(WorkoutSet set);

    @Query("DELETE FROM workout_sets WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT * FROM workout_sets WHERE id = :id")
    WorkoutSet getByIdSync(int id);

    @Query("SELECT * FROM workout_sets WHERE id = :id")
    LiveData<WorkoutSet> observeById(int id);

    @Query("SELECT * FROM workout_sets WHERE equipmentId = :equipmentId ORDER BY dateMs DESC, id DESC")
    List<WorkoutSet> getSetsForEquipmentSync(int equipmentId);

    @Query("SELECT * FROM workout_sets WHERE equipmentId = :equipmentId ORDER BY dateMs DESC, id DESC")
    LiveData<List<WorkoutSet>> observeForEquipment(int equipmentId);

    @Query("SELECT * FROM workout_sets WHERE equipmentId = :equipmentId ORDER BY dateMs DESC, id DESC LIMIT 1")
    WorkoutSet getLastSetSync(int equipmentId);

    @Query("SELECT * FROM workout_sets WHERE equipmentId = :equipmentId ORDER BY weightKg DESC, reps DESC, dateMs DESC LIMIT 1")
    WorkoutSet getBestSetSync(int equipmentId);

    @Query("SELECT s.id AS setId, s.equipmentId AS equipmentId, e.name AS equipmentName, " +
            "e.muscleGroup AS muscleGroup, s.weightKg AS weightKg, s.reps AS reps, " +
            "s.dateMs AS dateMs, s.isPr AS isPr, s.photoPath AS photoPath " +
            "FROM workout_sets s INNER JOIN equipment e ON e.id = s.equipmentId " +
            "ORDER BY s.dateMs DESC, s.id DESC")
    LiveData<List<WorkoutSetWithEquipmentName>> observeHistory();

    @Query("SELECT s.id AS setId, s.equipmentId AS equipmentId, e.name AS equipmentName, " +
            "e.muscleGroup AS muscleGroup, s.weightKg AS weightKg, s.reps AS reps, " +
            "s.dateMs AS dateMs, s.isPr AS isPr, s.photoPath AS photoPath " +
            "FROM workout_sets s INNER JOIN equipment e ON e.id = s.equipmentId " +
            "WHERE s.equipmentId = :equipmentId " +
            "ORDER BY s.dateMs DESC, s.id DESC")
    LiveData<List<WorkoutSetWithEquipmentName>> observeHistoryForEquipment(int equipmentId);

    @Query("SELECT COUNT(*) FROM workout_sets WHERE dateMs >= :start AND dateMs < :end")
    LiveData<Integer> observeTodaySetsCount(long start, long end);

    @Query("SELECT COUNT(*) FROM workout_sets WHERE dateMs >= :start AND dateMs < :end")
    int todaySetsCountSync(long start, long end);

    @Query("SELECT COALESCE(SUM(weightKg * reps), 0) AS totalVolume, COUNT(*) AS setCount, MAX(weightKg) AS maxWeightKg " +
            "FROM workout_sets WHERE dateMs >= :start AND dateMs < :end")
    LiveData<TodayStats> observeTodayStats(long start, long end);

    @Query("SELECT COUNT(*) FROM workout_sets WHERE dateMs >= :start AND dateMs < :end AND isPr = 1")
    LiveData<Integer> observeTodayPrCount(long start, long end);

    @Query("SELECT date(dateMs / 1000, 'unixepoch', 'localtime') AS day, " +
            "SUM(weightKg * reps) AS totalVolume, COUNT(*) AS setCount, MAX(weightKg) AS maxWeightKg " +
            "FROM workout_sets WHERE dateMs >= :start GROUP BY day ORDER BY day")
    LiveData<List<DailyVolume>> observeDailyVolume(long start);

    @Query("SELECT e.muscleGroup AS muscleGroup, SUM(ws.weightKg * ws.reps) AS totalVolume, COUNT(*) AS setCount " +
            "FROM workout_sets ws INNER JOIN equipment e ON e.id = ws.equipmentId " +
            "WHERE ws.dateMs >= :start GROUP BY e.muscleGroup ORDER BY totalVolume DESC")
    LiveData<List<MuscleGroupVolume>> observeMuscleVolumes(long start);

    @Query("SELECT COUNT(*) FROM workout_sets WHERE dateMs < :threshold")
    int countOldSync(long threshold);

    @Query("SELECT COUNT(*) FROM workout_sets WHERE dateMs < :threshold")
    LiveData<Integer> observeOldCount(long threshold);

    @Query("SELECT photoPath FROM workout_sets WHERE dateMs < :threshold AND photoPath IS NOT NULL")
    List<String> photoPathsOldSync(long threshold);

    @Query("DELETE FROM workout_sets WHERE dateMs < :threshold")
    int deleteOldSync(long threshold);

    @Query("SELECT s.id AS setId, s.equipmentId AS equipmentId, e.name AS equipmentName, " +
            "e.muscleGroup AS muscleGroup, s.weightKg AS weightKg, s.reps AS reps, " +
            "s.dateMs AS dateMs, s.isPr AS isPr " +
            "FROM workout_sets s INNER JOIN equipment e ON e.id = s.equipmentId " +
            "ORDER BY s.dateMs DESC, s.id DESC")
    LiveData<List<ExportRow>> observeExportRows();

    @Query("SELECT s.id AS setId, s.equipmentId AS equipmentId, e.name AS equipmentName, " +
            "e.muscleGroup AS muscleGroup, s.weightKg AS weightKg, s.reps AS reps, " +
            "s.dateMs AS dateMs, s.isPr AS isPr " +
            "FROM workout_sets s INNER JOIN equipment e ON e.id = s.equipmentId " +
            "ORDER BY s.dateMs DESC, s.id DESC")
    List<ExportRow> getExportRowsSync();
}
