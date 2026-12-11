package com.example.pharma.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.pharma.data.dao.ConflictRuleDao;
import com.example.pharma.data.dao.IntakeDao;
import com.example.pharma.data.dao.MedicineDao;
import com.example.pharma.data.dao.SubstanceDao;
import com.example.pharma.data.entity.ConflictRule;
import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.IntakeStatus;
import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.MedicineSubstance;
import com.example.pharma.data.entity.Substance;
import com.example.pharma.data.relation.IntakeWithMedicine;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.notifications.ReminderScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongConsumer;

/**
 * Single source of data for the UI. Every database write runs on one background
 * executor; LiveData queries are delivered by Room on the main thread.
 */
public final class PharmaRepository {
    private static volatile PharmaRepository instance;

    private final AppDatabase database;
    private final MedicineDao medicineDao;
    private final SubstanceDao substanceDao;
    private final ConflictRuleDao ruleDao;
    private final IntakeDao intakeDao;
    private final Context appContext;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private PharmaRepository(Context context) {
        appContext = context.getApplicationContext();
        database = AppDatabase.get(appContext);
        medicineDao = database.medicineDao();
        substanceDao = database.substanceDao();
        ruleDao = database.conflictRuleDao();
        intakeDao = database.intakeDao();
    }

    public static PharmaRepository get(Context context) {
        if (instance == null) {
            synchronized (PharmaRepository.class) {
                if (instance == null) {
                    instance = new PharmaRepository(context);
                }
            }
        }
        return instance;
    }

    public LiveData<List<MedicineWithSubstances>> observeMedicines() {
        return medicineDao.observeAllWithSubstances();
    }

    public LiveData<MedicineWithSubstances> observeMedicine(int medicineId) {
        return medicineDao.observeById(medicineId);
    }

    public LiveData<List<Substance>> observeSubstances() {
        return substanceDao.observeAll();
    }

    public LiveData<List<ConflictRule>> observeRules() {
        return ruleDao.observeAll();
    }

    public LiveData<List<Intake>> observeIntakes(int medicineId) {
        return intakeDao.observeForMedicine(medicineId);
    }

    public LiveData<IntakeWithMedicine> observeNextIntake() {
        return intakeDao.observeNextPlanned();
    }

    public LiveData<Integer> observePlannedCount() {
        return intakeDao.observePlannedCount();
    }

    public void addMedicine(Medicine medicine,
                            List<Integer> substanceIds,
                            LongConsumer onInserted) {
        io.execute(() -> {
            long id = database.runInTransaction(() -> {
                long newId = medicineDao.insert(medicine);
                replaceLinks((int) newId, substanceIds);
                return newId;
            });
            post(() -> {
                if (onInserted != null) {
                    onInserted.accept(id);
                }
            });
        });
    }

    public void updateMedicine(Medicine medicine,
                               List<Integer> substanceIds,
                               Runnable onUpdated) {
        io.execute(() -> {
            database.runInTransaction(() -> {
                medicineDao.update(medicine);
                medicineDao.deleteLinks(medicine.id);
                replaceLinks(medicine.id, substanceIds);
            });
            post(onUpdated);
        });
    }

    public void deleteMedicine(int medicineId, Runnable onDeleted) {
        ReminderScheduler.cancelForMedicine(appContext, medicineId);
        io.execute(() -> {
            medicineDao.deleteById(medicineId);
            post(onDeleted);
        });
    }

    public void addIntake(Medicine medicine,
                          long scheduledAt,
                          String dose,
                          LongConsumer onInserted) {
        io.execute(() -> {
            Intake intake = new Intake(medicine.id, scheduledAt, dose);
            long id = intakeDao.insert(intake);
            intake.id = (int) id;
            ReminderScheduler.schedule(appContext, intake, medicine);
            post(() -> {
                if (onInserted != null) {
                    onInserted.accept(id);
                }
            });
        });
    }

    public void markTaken(Intake intake) {
        ReminderScheduler.cancel(appContext, intake.id);
        io.execute(() -> {
            intake.status = IntakeStatus.TAKEN;
            intake.takenAt = System.currentTimeMillis();
            intakeDao.update(intake);
        });
    }

    public void deleteIntake(Intake intake, Runnable onDeleted) {
        ReminderScheduler.cancel(appContext, intake.id);
        io.execute(() -> {
            intakeDao.delete(intake);
            post(onDeleted);
        });
    }

    /** Fills the empty database with a small, deliberately conflicting set. */
    public void seedDemo(Runnable onDone) {
        io.execute(() -> {
            if (medicineDao.countSync() > 0) {
                post(onDone);
                return;
            }

            long now = System.currentTimeMillis();
            Medicine warfarin = insertDemoMedicine(
                    "Варфарин", "таблетки", "2,5 мг",
                    new int[]{SubstanceIds.WARFARIN});
            Medicine ibuprofen = insertDemoMedicine(
                    "Ибупрофен", "таблетки", "200 мг",
                    new int[]{SubstanceIds.IBUPROFEN});
            insertDemoMedicine(
                    "Аспирин Кардио", "таблетки", "100 мг",
                    new int[]{SubstanceIds.ACETYLSALICYLIC_ACID});
            Medicine simvastatin = insertDemoMedicine(
                    "Симвастатин", "таблетки", "20 мг",
                    new int[]{SubstanceIds.SIMVASTATIN});
            Medicine erythromycin = insertDemoMedicine(
                    "Эритромицин", "таблетки", "500 мг",
                    new int[]{SubstanceIds.ERYTHROMYCIN});
            Medicine omeprazole = insertDemoMedicine(
                    "Омепразол", "капсулы", "20 мг",
                    new int[]{SubstanceIds.OMEPRAZOLE});

            addDemoIntake(warfarin, now + hours(2), "2,5 мг");
            addDemoIntake(ibuprofen, now + hours(4), "200 мг");
            addDemoIntake(simvastatin, now + hours(8), "20 мг");
            addDemoIntake(erythromycin, now + hours(9), "500 мг");
            addDemoIntake(omeprazole, now + hours(26), "20 мг");

            post(onDone);
        });
    }

    private long hours(int value) {
        return value * 60L * 60L * 1000L;
    }

    private Medicine insertDemoMedicine(String name,
                                        String form,
                                        String dosage,
                                        int[] substanceIds) {
        Medicine medicine = new Medicine(name, form, dosage);
        long id = database.runInTransaction(() -> {
            long newId = medicineDao.insert(medicine);
            List<MedicineSubstance> links = new ArrayList<>(substanceIds.length);
            for (int substanceId : substanceIds) {
                links.add(new MedicineSubstance((int) newId, substanceId));
            }
            medicineDao.insertLinks(links);
            return newId;
        });
        medicine.id = (int) id;
        return medicine;
    }

    private void addDemoIntake(Medicine medicine, long scheduledAt, String dose) {
        Intake intake = new Intake(medicine.id, scheduledAt, dose);
        long id = intakeDao.insert(intake);
        intake.id = (int) id;
        ReminderScheduler.schedule(appContext, intake, medicine);
    }

    private void replaceLinks(int medicineId, List<Integer> substanceIds) {
        if (substanceIds == null || substanceIds.isEmpty()) {
            return;
        }
        List<MedicineSubstance> links = new ArrayList<>(substanceIds.size());
        for (Integer substanceId : substanceIds) {
            if (substanceId != null) {
                links.add(new MedicineSubstance(medicineId, substanceId));
            }
        }
        if (!links.isEmpty()) {
            medicineDao.insertLinks(links);
        }
    }

    private void post(Runnable action) {
        if (action != null) {
            mainHandler.post(action);
        }
    }
}
