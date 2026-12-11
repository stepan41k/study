package com.example.gymtracker.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.gymtracker.data.dao.EquipmentDao;
import com.example.gymtracker.data.dao.WorkoutSetDao;
import com.example.gymtracker.data.entity.Equipment;
import com.example.gymtracker.data.entity.WorkoutSet;

@Database(
        entities = {Equipment.class, WorkoutSet.class},
        version = 1,
        exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DATABASE_NAME = "gym-tracker.db";
    private static volatile AppDatabase instance;

    public abstract EquipmentDao equipmentDao();

    public abstract WorkoutSetDao workoutSetDao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME)
                            .build();
                }
            }
        }
        return instance;
    }
}
