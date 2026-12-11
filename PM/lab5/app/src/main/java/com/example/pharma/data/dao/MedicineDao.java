package com.example.pharma.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.MedicineSubstance;
import com.example.pharma.data.relation.MedicineWithSubstances;

import java.util.List;

@Dao
public interface MedicineDao {
    @Transaction
    @Query("SELECT * FROM medicine ORDER BY name COLLATE NOCASE")
    LiveData<List<MedicineWithSubstances>> observeAllWithSubstances();

    @Transaction
    @Query("SELECT * FROM medicine WHERE id = :id")
    LiveData<MedicineWithSubstances> observeById(int id);

    @Transaction
    @Query("SELECT * FROM medicine WHERE id = :id")
    MedicineWithSubstances getByIdSync(int id);

    @Query("SELECT COUNT(*) FROM medicine")
    int countSync();

    @Insert
    long insert(Medicine medicine);

    @Update
    int update(Medicine medicine);

    @Query("DELETE FROM medicine WHERE id = :id")
    void deleteById(int id);

    @Insert
    void insertLinks(List<MedicineSubstance> links);

    @Query("DELETE FROM medicine_substance WHERE medicineId = :medicineId")
    void deleteLinks(int medicineId);
}
