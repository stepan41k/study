package com.example.lab7;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CoachContextTest {
    @Test public void withoutContextOnlySendsSystemPromptAndCurrentQuestion() {
        var messages = TrainingModel.messagesFor(null, "Как размяться?", false);

        assertEquals(2, messages.size());
        assertEquals("system", messages.get(0).role);
        assertEquals("user", messages.get(1).role);
        assertEquals("Как размяться?", messages.get(1).content);
    }

    @Test public void withContextIncludesWorkoutDataInTheCurrentQuestion() {
        var exercise = new TrainingStore.Recent();
        exercise.title = "Ноги";
        exercise.name = "Присед";
        exercise.sets = 3;
        exercise.reps = 10;
        exercise.grams = 20_000;
        var data = (TrainingStore.Data) Proxy.newProxyInstance(
                TrainingStore.Data.class.getClassLoader(), new Class<?>[]{TrainingStore.Data.class},
                (proxy, method, args) -> {
                    assertEquals("context", method.getName());
                    return Arrays.asList(exercise);
                });

        var messages = TrainingModel.messagesFor(data, "Какой вес выбрать?", true);

        assertEquals(2, messages.size());
        assertEquals("user", messages.get(1).role);
        assertTrue(messages.get(1).content.startsWith("Какой вес выбрать?"));
        assertTrue(messages.get(1).content.contains("Ноги · Присед · 3×10 · 20.0 кг"));
    }
}
