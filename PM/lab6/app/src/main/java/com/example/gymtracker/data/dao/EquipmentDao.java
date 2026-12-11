package com.example.gymtracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.gymtracker.data.entity.Equipment;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;

import java.util.List;

@Dao
public interface EquipmentDao {

    @Insert
    long insert(Equipment equipment);

    @Update
    void update(Equipment equipment);

    @Delete
    void delete(Equipment equipment);

    @Query("DELETE FROM equipment WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT * FROM equipment ORDER BY name COLLATE NOCASE")
    LiveData<List<Equipment>> observeAll();

    @Query("SELECT * FROM equipment WHERE id = :id")
    LiveData<Equipment> observeById(int id);

    @Query("SELECT * FROM equipment WHERE id = :id")
    Equipment getByIdSync(int id);

    @Query("SELECT * FROM equipment ORDER BY name COLLATE NOCASE")
    List<Equipment> getAllSync();

    @Query("SELECT COUNT(*) FROM equipment")
    int countSync();

    @Query("SELECT COUNT(*) FROM equipment")
    LiveData<Integer> observeCount();

    @Query("DELETE FROM equipment")
    int deleteAllSync();

    @Query("SELECT DISTINCT muscleGroup FROM equipment ORDER BY muscleGroup")
    LiveData<List<String>> observeMuscleGroups();

    @Query("SELECT * FROM equipment WHERE muscleGroup = :muscleGroup ORDER BY name COLLATE NOCASE")
    LiveData<List<Equipment>> observeByMuscleGroup(String muscleGroup);

    // Поиск по подстроке (LIKE с параметром) + фильтр по группе мышц +
    // агрегаты (MAX, COUNT, SUM, AVG) и соединение с workout_sets.
    @Query("SELECT " +
            "e.id AS equipmentId, " +
            "e.name AS name, " +
            "e.muscleGroup AS muscleGroup, " +
            "MAX(ws.weightKg) AS maxWeightKg, " +
            "(SELECT ws2.reps FROM workout_sets ws2 " +
            " WHERE ws2.equipmentId = e.id " +
            " ORDER BY ws2.weightKg DESC, ws2.reps DESC, ws2.dateMs DESC LIMIT 1) AS maxWeightReps, " +
            "COUNT(ws.id) AS setCount, " +
            "COALESCE(SUM(ws.weightKg * ws.reps), 0) AS totalVolume, " +
            "AVG(ws.weightKg) AS avgWeightKg, " +
            "MAX(ws.dateMs) AS lastTrainedMs " +
            "FROM equipment e " +
            "LEFT JOIN workout_sets ws ON ws.equipmentId = e.id " +
            "WHERE (:q = '' OR LOWER(e.name) LIKE LOWER(:q)) " +
            "AND (:muscleGroup = '' OR e.muscleGroup = :muscleGroup) " +
            "GROUP BY e.id " +
            "ORDER BY CASE WHEN MAX(ws.dateMs) IS NULL THEN 1 ELSE 0 END, " +
            "MAX(ws.dateMs) DESC, e.name COLLATE NOCASE")
    LiveData<List<EquipmentWithMaxSet>> observeEquipment(String q, String muscleGroup);
}

