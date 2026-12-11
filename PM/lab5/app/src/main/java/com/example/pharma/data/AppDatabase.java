package com.example.pharma.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.pharma.data.dao.ConflictRuleDao;
import com.example.pharma.data.dao.IntakeDao;
import com.example.pharma.data.dao.MedicineDao;
import com.example.pharma.data.dao.SubstanceDao;
import com.example.pharma.data.entity.ConflictRule;
import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.MedicineSubstance;
import com.example.pharma.data.entity.Substance;

@Database(
        entities = {
                Medicine.class,
                Substance.class,
                MedicineSubstance.class,
                ConflictRule.class,
                Intake.class
        },
        version = 1,
        exportSchema = true)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DATABASE_NAME = "pharma-tracker.db";
    private static volatile AppDatabase instance;

    public abstract MedicineDao medicineDao();

    public abstract SubstanceDao substanceDao();

    public abstract ConflictRuleDao conflictRuleDao();

    public abstract IntakeDao intakeDao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME)
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    SeedData.insert(db);
                                }
                            })
                            .build();
                }
            }
        }
        return instance;
    }
}
