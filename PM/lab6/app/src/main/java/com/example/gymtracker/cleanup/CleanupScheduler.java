package com.example.gymtracker.cleanup;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.gymtracker.cleanup.CleanupWorker;

import java.util.concurrent.TimeUnit;

/**
 * Периодическая задача: раз в сутки.
 */
public final class CleanupScheduler {
    private static final String UNIQUE_WORK = "gym_cleanup_periodic";

    public static void schedule(Context context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                new PeriodicWorkRequest.Builder(
                        CleanupWorker.class, 1, TimeUnit.DAYS)
                        .build());
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK);
    }
}
