package com.example.lab7;

import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class JournalSearchTest {
    @Test public void dayScopeAndCaseInsensitiveSearchWithLiteralWildcards() throws Exception {
        var app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var db = Room.inMemoryDatabaseBuilder(app, TrainingStore.Database.class).build();
        try {
            var data = db.data();
            var date = Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"));
            date.clear();
            date.set(2026, Calendar.MARCH, 29);
            long start = JournalQuery.startOfDay(date).getTimeInMillis();
            long end = JournalQuery.plusDays(date, 1).getTimeInMillis();
            assertEquals(TimeUnit.HOURS.toMillis(23), end - start);
            long older = workout(data, "Ноги", start - 1);
            long matching = workout(data, "Силовая", end - 1);
            long another = workout(data, "ЛЁГКАЯ", start);
            workout(data, "За пределом дня", end);
            var exercise = new TrainingStore.Exercise();
            exercise.workoutId = matching;
            exercise.name = "Присёд [узкий]?*";
            data.insert(exercise);

            var day = read(data.sessions(start, end, "", 10, 0));
            assertEquals(2, day.size());
            assertEquals(matching, day.get(0).workout.id);
            assertEquals(another, read(data.sessions(start, end, "", 1, 1)).get(0).workout.id);
            assertEquals(another, read(data.sessions(start, end, JournalQuery.pattern("легкая"), 5, 0))
                    .get(0).workout.id);
            var byExercise = read(data.sessions(start, end, JournalQuery.pattern("ПРИСЕД [УЗКИЙ]?*"), 5, 0));
            assertEquals(1, byExercise.size());
            assertEquals(matching, byExercise.get(0).workout.id);
            assertEquals("Присёд [узкий]?*", byExercise.get(0).exercises.get(0).name);
            assertEquals(older, read(data.sessions(Long.MIN_VALUE, Long.MAX_VALUE,
                    JournalQuery.pattern("НОГИ"), 5, 0)).get(0).workout.id);
            assertEquals(2, read(data.workoutDates(start, end)).size());
        } finally {
            db.close();
        }
    }

    private long workout(TrainingStore.Data data, String title, long date) {
        var workout = new TrainingStore.Workout();
        workout.title = title;
        workout.date = date;
        return data.insert(workout);
    }

    private static <T> T read(LiveData<T> source) throws Exception {
        var value = new AtomicReference<T>();
        var ready = new CountDownLatch(1);
        var main = new Handler(Looper.getMainLooper());
        Observer<T> observer = result -> {
            value.set(result);
            ready.countDown();
        };
        main.post(() -> source.observeForever(observer));
        try {
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            return value.get();
        } finally {
            main.post(() -> source.removeObserver(observer));
        }
    }
}
