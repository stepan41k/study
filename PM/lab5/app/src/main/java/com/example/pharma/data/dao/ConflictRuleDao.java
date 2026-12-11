package com.example.pharma.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.pharma.data.entity.ConflictRule;

import java.util.List;

@Dao
public interface ConflictRuleDao {
    @Query("SELECT * FROM conflict_rule ORDER BY id")
    LiveData<List<ConflictRule>> observeAll();

    @Query("SELECT * FROM conflict_rule ORDER BY id")
    List<ConflictRule> getAllSync();

    @Query("SELECT COUNT(*) FROM conflict_rule")
    int countSync();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<ConflictRule> rules);
}
