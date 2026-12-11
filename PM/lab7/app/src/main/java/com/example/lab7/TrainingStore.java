package com.example.lab7;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class TrainingStore {
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static Database database;
    private static final androidx.room.migration.Migration INDEX_WORKOUT_DATE =
            new androidx.room.migration.Migration(1, 2) {
                @Override public void migrate(@NonNull androidx.sqlite.db.SupportSQLiteDatabase db) {
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_Workout_date ON Workout(date)");
                }
            };

    private static final androidx.room.migration.Migration WORKOUT_DETAILS =
            new androidx.room.migration.Migration(2, 3) {
                @Override public void migrate(@NonNull androidx.sqlite.db.SupportSQLiteDatabase db) {
                    db.execSQL("ALTER TABLE Workout ADD COLUMN description TEXT NOT NULL DEFAULT ''");
                    db.execSQL("ALTER TABLE Workout ADD COLUMN notes TEXT NOT NULL DEFAULT ''");
                    db.execSQL("ALTER TABLE Workout ADD COLUMN durationMinutes INTEGER NOT NULL DEFAULT 45");
                    db.execSQL("ALTER TABLE Workout ADD COLUMN reminderRequested INTEGER NOT NULL DEFAULT 0");
                }
            };

    private static final androidx.room.migration.Migration ANSWER_SOURCE =
            new androidx.room.migration.Migration(3, 4) {
                @Override public void migrate(@NonNull androidx.sqlite.db.SupportSQLiteDatabase db) {
                    db.execSQL("ALTER TABLE Exchange ADD COLUMN source TEXT NOT NULL DEFAULT ''");
                }
            };

    static synchronized Data data(Context context) {
        if (database == null) database = Room.databaseBuilder(context.getApplicationContext(),
                Database.class, "tempo.db").addMigrations(INDEX_WORKOUT_DATE, WORKOUT_DETAILS, ANSWER_SOURCE).build();
        return database.data();
    }

    @Entity(indices = @Index("date"))
    public static class Workout {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String title = "";
        public long date;
        @ColumnInfo(defaultValue = "''") @NonNull public String description = "";
        @ColumnInfo(defaultValue = "''") @NonNull public String notes = "";
        @ColumnInfo(defaultValue = "45") public int durationMinutes = 45;
        @ColumnInfo(defaultValue = "0") public boolean reminderRequested;
    }

    @Entity(indices = {@Index("workoutId"), @Index("name")},
            foreignKeys = @ForeignKey(entity = Workout.class, parentColumns = "id",
                    childColumns = "workoutId", onDelete = ForeignKey.CASCADE))
    public static class Exercise {
        @PrimaryKey(autoGenerate = true) public long id;
        public long workoutId;
        @NonNull public String name = "";
        public int sets, reps, grams;
    }

    public static class Session {
        @Embedded public Workout workout;
        @Relation(parentColumn = "id", entityColumn = "workoutId")
        public List<Exercise> exercises;
    }

    public static class Recent {
        public String title, name;
        public long date;
        public int sets, reps, grams;
    }

    public static class ExportRow extends Recent {
        public String description, notes;
        public int durationMinutes;
    }

    @Entity
    public static class Exchange {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String question = "", answer = "";
        public boolean includedHistory;
        public String nextTitle;
        public int nextMinutes;
        @ColumnInfo(defaultValue = "''") @NonNull public String source = "";
    }

    @Dao
    interface Data {
        @Insert long insert(Workout workout);
        @Query("""
            UPDATE Workout SET title = :title, date = :date, description = :description,
                               durationMinutes = :minutes, reminderRequested = :reminder
            WHERE id = :id
            """)
        int updateWorkout(long id, String title, long date, String description, int minutes, boolean reminder);
        @Query("UPDATE Workout SET notes = :notes WHERE id = :id")
        int updateNotes(long id, String notes);
        @Transaction
        @Query("SELECT * FROM Workout WHERE id = :id")
        LiveData<Session> workout(long id);
        @Insert long insert(Exercise exercise);
        @Insert long insert(Exchange exchange);
        @Query("DELETE FROM Workout WHERE id=:id") int deleteWorkout(long id);
        @Query("DELETE FROM Exercise WHERE id=:id") int deleteExercise(long id);

        @Transaction
        @Query("""
            SELECT w.* FROM Workout w
            WHERE w.date >= :start AND w.date < :end
              AND (:pattern = '' OR w.title GLOB :pattern OR EXISTS (
                    SELECT 1 FROM Exercise e WHERE e.workoutId = w.id AND e.name GLOB :pattern
              ))
            ORDER BY w.date DESC,w.id DESC LIMIT :limit OFFSET :offset
            """)
        LiveData<List<Session>> sessions(long start, long end, String pattern, int limit, int offset);

        @Query("SELECT DISTINCT date FROM Workout WHERE date >= :start AND date < :end")
        LiveData<List<Long>> workoutDates(long start, long end);

        @Query("""
            SELECT w.title, w.date, e.name, e.sets, e.reps, e.grams
            FROM Exercise e JOIN Workout w ON w.id=e.workoutId
            WHERE w.date <= :now
            ORDER BY w.date DESC,e.id DESC LIMIT 20
            """)
        List<Recent> context(long now);

        @Query("SELECT * FROM Exchange ORDER BY id")
        List<Exchange> exportChat();

        @Query("""
            SELECT w.title, w.date, w.description, w.notes, w.durationMinutes, e.name, coalesce(e.sets,0) AS sets,
                   coalesce(e.reps,0) AS reps, coalesce(e.grams,0) AS grams
            FROM Workout w LEFT JOIN Exercise e ON e.workoutId=w.id
            ORDER BY w.date DESC,w.id DESC,e.id
            """)
        List<ExportRow> exportWorkouts();

        @Query("SELECT * FROM Exchange ORDER BY id DESC LIMIT :limit")
        LiveData<List<Exchange>> chat(int limit);

    }

    @androidx.room.Database(entities = {Workout.class, Exercise.class, Exchange.class}, version = 4, exportSchema = false)
    public abstract static class Database extends RoomDatabase {
        abstract Data data();
    }
}
