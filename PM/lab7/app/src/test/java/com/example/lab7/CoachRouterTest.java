package com.example.lab7;

import org.junit.Test;
import static org.junit.Assert.*;

public class CoachRouterTest {
    @Test public void internetPrefersCloudEvenWhenLocalModelExists() throws Exception {
        var cloud = CoachApi.parse("Облачный ответ");
        var result = CoachRouter.ask(true, true, () -> cloud, () -> {
            throw new AssertionError("Local model should remain idle");
        });
        assertSame(cloud, result.suggestion());
        assertFalse(result.onDevice());
    }

    @Test public void offlineDoesNotCallTheCloud() throws Exception {
        var result = CoachRouter.ask(false, true, () -> {
            throw new AssertionError("Cloud should not be called in airplane mode");
        }, () -> CoachApi.parse("Локальный ответ"));
        assertTrue(result.onDevice());
    }

    @Test public void failedCloudUsesInstalledLocalModel() throws Exception {
        var result = CoachRouter.ask(true, true, () -> {
            throw new CoachApi.Failure("Облако недоступно");
        }, () -> CoachApi.parse("Локальный ответ"));
        assertTrue(result.onDevice());
    }

    @Test public void offlineWithoutModelExplainsHowToPrepareIt() {
        var error = assertThrows(CoachApi.Failure.class, () -> CoachRouter.ask(false, false,
                () -> { throw new AssertionError(); }, () -> { throw new AssertionError(); }));
        assertTrue(error.getMessage().contains("Импортируйте Gemma"));
    }
}
