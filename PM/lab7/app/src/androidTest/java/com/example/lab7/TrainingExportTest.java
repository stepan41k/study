package com.example.lab7;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.StringWriter;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TrainingExportTest {
    @Test public void exportsSavedConversationAndJournalIncludingEmptyWorkouts() throws Exception {
        var app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var db = Room.inMemoryDatabaseBuilder(app, TrainingStore.Database.class).build();
        try {
            var data = db.data();
            var empty = new TrainingStore.Workout();
            empty.title = "Восстановление";
            data.insert(empty);
            var workout = new TrainingStore.Workout();
            workout.title = "Тренировка";
            long id = data.insert(workout);
            assertEquals(1, data.updateNotes(id, "Заметка после тренировки"));
            assertEquals(1, data.updateWorkout(id, workout.title, workout.date, "Работа над техникой", 45, true));
            var exercise = new TrainingStore.Exercise();
            exercise.workoutId = id;
            exercise.name = "=Присед";
            exercise.sets = 3;
            exercise.reps = 8;
            exercise.grams = 17500;
            data.insert(exercise);
            var first = new TrainingStore.Exchange();
            first.question = "Разминка?";
            first.answer = "Разминайтесь постепенно.";
            data.insert(first);
            var second = new TrainingStore.Exchange();
            second.question = "Следующая тренировка?";
            second.answer = "Разминка и присед.";
            second.nextTitle = "Тренировка ног";
            second.nextMinutes = 35;
            data.insert(second);

            var txt = new StringWriter();
            TrainingExport.chat(data, txt);
            assertTrue(txt.toString().indexOf(first.question) < txt.toString().indexOf(second.question));
            assertTrue(txt.toString().contains(first.answer));
            assertTrue(txt.toString().contains("Тренировка ног · 35 мин"));
            var csv = new StringWriter();
            TrainingExport.workouts(data, csv);
            assertTrue(csv.toString().contains("\"Восстановление\",,,,,45,\"\",\"\"\r\n"));
            assertTrue(csv.toString().contains("\"'=Присед\",3,8,17.5,45,\"Работа над техникой\",\"Заметка после тренировки\"\r\n"));
        } finally {
            db.close();
        }
    }
}
