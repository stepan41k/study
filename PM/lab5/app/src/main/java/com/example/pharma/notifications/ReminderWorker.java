package com.example.pharma.notifications;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.pharma.data.AppDatabase;
import com.example.pharma.data.entity.IntakeStatus;
import com.example.pharma.data.relation.IntakeWithMedicine;

/**
 * Runs on a background thread provided by WorkManager. WorkManager persists the
 * request, so a scheduled reminder survives process death and reboot.
 */
public class ReminderWorker extends Worker {
    public static final String KEY_INTAKE_ID = "intake_id";
    public static final String KEY_TEST_MEDICINE_ID = "test_medicine_id";
    public static final String KEY_TEST_MEDICINE_NAME = "test_medicine_name";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        int testMedicineId = getInputData().getInt(KEY_TEST_MEDICINE_ID, -1);
        if (testMedicineId > 0) {
            String name = getInputData().getString(KEY_TEST_MEDICINE_NAME);
            NotificationHelper.showTestReminder(
                    context,
                    testMedicineId,
                    name == null ? "препарат" : name);
            return Result.success();
        }

        int intakeId = getInputData().getInt(KEY_INTAKE_ID, -1);
        if (intakeId <= 0) {
            return Result.failure();
        }

        AppDatabase database = AppDatabase.get(context);
        IntakeWithMedicine item = database.intakeDao().getWithMedicineSync(intakeId);
        if (item == null || item.intake.status != IntakeStatus.PLANNED) {
            return Result.success();
        }

        NotificationHelper.showIntakeReminder(context, item);
        return Result.success();
    }
}
