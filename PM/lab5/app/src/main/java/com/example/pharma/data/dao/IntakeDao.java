package com.example.pharma.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.relation.IntakeWithMedicine;

import java.util.List;

@Dao
public interface IntakeDao {
    @Query("SELECT * FROM intake WHERE medicineId = :medicineId ORDER BY scheduledAt")
    LiveData<List<Intake>> observeForMedicine(int medicineId);

    @Transaction
    @Query("SELECT * FROM intake WHERE status = 'PLANNED' ORDER BY scheduledAt LIMIT 1")
    LiveData<IntakeWithMedicine> observeNextPlanned();

    @Query("SELECT COUNT(*) FROM intake WHERE status = 'PLANNED'")
    LiveData<Integer> observePlannedCount();

    @Query("SELECT * FROM intake WHERE medicineId = :medicineId ORDER BY scheduledAt DESC")
    List<Intake> getForMedicineSync(int medicineId);

    @Query("SELECT * FROM intake WHERE medicineId = :medicineId AND status = 'PLANNED' "
            + "ORDER BY scheduledAt")
    List<Intake> getPlannedForMedicineSync(int medicineId);

    @Transaction
    @Query("SELECT * FROM intake WHERE id = :id")
    IntakeWithMedicine getWithMedicineSync(int id);

    @Query("SELECT * FROM intake WHERE id = :id")
    Intake getByIdSync(int id);

    @Insert
    long insert(Intake intake);

    @Update
    void update(Intake intake);

    @Delete
    void delete(Intake intake);
}
