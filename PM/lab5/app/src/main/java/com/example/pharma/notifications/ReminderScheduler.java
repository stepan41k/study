package com.example.pharma.notifications;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.Medicine;

import java.util.concurrent.TimeUnit;

/** All WorkManager operations live here, so reminder lifecycle stays consistent. */
public final class ReminderScheduler {
    private static final String TAG_PREFIX_INTAKE = "intake-";
    private static final String TAG_PREFIX_MEDICINE = "medicine-";

    private ReminderScheduler() {
    }

    public static void schedule(Context context, Intake intake, Medicine medicine) {
        long delay = intake.scheduledAt - System.currentTimeMillis();
        if (delay <= 0) {
            return;
        }

        Data input = new Data.Builder()
                .putInt(ReminderWorker.KEY_INTAKE_ID, intake.id)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .addTag(TAG_PREFIX_INTAKE + intake.id)
                .addTag(TAG_PREFIX_MEDICINE + medicine.id)
                .build();

        WorkManager.getInstance(context).enqueueUniqueWork(
                TAG_PREFIX_INTAKE + intake.id,
                ExistingWorkPolicy.REPLACE,
                request);
    }

    public static void scheduleTest(Context context, Medicine medicine) {
        Data input = new Data.Builder()
                .putInt(ReminderWorker.KEY_TEST_MEDICINE_ID, medicine.id)
                .putString(ReminderWorker.KEY_TEST_MEDICINE_NAME, medicine.name)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(10, TimeUnit.SECONDS)
                .setInputData(input)
                .addTag("test-" + medicine.id)
                .addTag(TAG_PREFIX_MEDICINE + medicine.id)
                .build();

        WorkManager.getInstance(context).enqueueUniqueWork(
                "test-" + medicine.id,
                ExistingWorkPolicy.REPLACE,
                request);
    }

    public static void cancel(Context context, int intakeId) {
        WorkManager.getInstance(context).cancelUniqueWork(TAG_PREFIX_INTAKE + intakeId);
    }

    public static void cancelForMedicine(Context context, int medicineId) {
        WorkManager.getInstance(context).cancelAllWorkByTag(
                TAG_PREFIX_MEDICINE + medicineId);
    }
}
