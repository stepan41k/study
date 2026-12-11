package com.example.pharma.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.pharma.data.entity.Substance;

import java.util.List;

@Dao
public interface SubstanceDao {
    @Query("SELECT * FROM substance ORDER BY name COLLATE NOCASE")
    LiveData<List<Substance>> observeAll();

    @Query("SELECT * FROM substance ORDER BY name COLLATE NOCASE")
    List<Substance> getAllSync();

    @Query("SELECT COUNT(*) FROM substance")
    int countSync();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Substance substance);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<Substance> substances);
}
