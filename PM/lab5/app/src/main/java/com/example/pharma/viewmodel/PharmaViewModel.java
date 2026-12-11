package com.example.pharma.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.pharma.data.PharmaRepository;
import com.example.pharma.data.entity.ConflictRule;
import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.Substance;
import com.example.pharma.data.relation.IntakeWithMedicine;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.domain.ConflictRuleView;
import com.example.pharma.domain.InteractionChecker;
import com.example.pharma.domain.RiskReport;
import com.example.pharma.domain.TakenMedicine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongConsumer;

/**
 * Combines medicines and rules into one reactive risk report, and exposes the
 * repository operations without leaking SQL or threading to the activities.
 */
public class PharmaViewModel extends AndroidViewModel {
    private final PharmaRepository repository;

    private final LiveData<List<MedicineWithSubstances>> medicines;
    private final LiveData<List<ConflictRule>> rules;
    private final LiveData<List<Substance>> substances;
    private final MediatorLiveData<RiskReport> riskReport = new MediatorLiveData<>();

    private List<MedicineWithSubstances> latestMedicines = Collections.emptyList();
    private List<ConflictRule> latestRules = Collections.emptyList();
    private boolean medicinesReady;
    private boolean rulesReady;

    public PharmaViewModel(@NonNull Application application) {
        super(application);
        repository = PharmaRepository.get(application);
        medicines = repository.observeMedicines();
        rules = repository.observeRules();
        substances = repository.observeSubstances();

        riskReport.setValue(RiskReport.empty());
        riskReport.addSource(medicines, value -> {
            latestMedicines = value == null
                    ? Collections.emptyList()
                    : value;
            medicinesReady = true;
            recompute();
        });
        riskReport.addSource(rules, value -> {
            latestRules = value == null
                    ? Collections.emptyList()
                    : value;
            rulesReady = true;
            recompute();
        });
    }

    public LiveData<RiskReport> getRiskReport() {
        return riskReport;
    }

    public LiveData<List<MedicineWithSubstances>> getMedicines() {
        return medicines;
    }

    public LiveData<List<Substance>> getSubstances() {
        return substances;
    }

    public LiveData<MedicineWithSubstances> observeMedicine(int medicineId) {
        return repository.observeMedicine(medicineId);
    }

    public LiveData<List<Intake>> observeIntakes(int medicineId) {
        return repository.observeIntakes(medicineId);
    }

    public LiveData<IntakeWithMedicine> observeNextIntake() {
        return repository.observeNextIntake();
    }

    public LiveData<Integer> observePlannedCount() {
        return repository.observePlannedCount();
    }

    public void addMedicine(Medicine medicine,
                            List<Integer> substanceIds,
                            LongConsumer onInserted) {
        repository.addMedicine(medicine, substanceIds, onInserted);
    }

    public void updateMedicine(Medicine medicine,
                               List<Integer> substanceIds,
                               Runnable onUpdated) {
        repository.updateMedicine(medicine, substanceIds, onUpdated);
    }

    public void deleteMedicine(int medicineId, Runnable onDeleted) {
        repository.deleteMedicine(medicineId, onDeleted);
    }

    public void addIntake(Medicine medicine,
                          long scheduledAt,
                          String dose,
                          LongConsumer onInserted) {
        repository.addIntake(medicine, scheduledAt, dose, onInserted);
    }

    public void markTaken(Intake intake) {
        repository.markTaken(intake);
    }

    public void deleteIntake(Intake intake, Runnable onDeleted) {
        repository.deleteIntake(intake, onDeleted);
    }

    public void seedDemo(Runnable onDone) {
        repository.seedDemo(onDone);
    }

    private void recompute() {
        if (!medicinesReady || !rulesReady) {
            return;
        }
        List<ConflictRuleView> ruleViews = new ArrayList<>(latestRules.size());
        for (ConflictRule rule : latestRules) {
            ruleViews.add(new ConflictRuleView(
                    rule.id,
                    rule.substanceAId,
                    rule.substanceBId,
                    rule.severity,
                    rule.description,
                    rule.recommendation));
        }

        List<TakenMedicine> taken = new ArrayList<>(latestMedicines.size());
        for (MedicineWithSubstances item : latestMedicines) {
            Set<Integer> substanceIds = new HashSet<>();
            for (Substance substance : item.substances) {
                substanceIds.add(substance.id);
            }
            taken.add(new TakenMedicine(item.medicine.id, item.medicine.name, substanceIds));
        }

        riskReport.setValue(new InteractionChecker(ruleViews).check(taken));
    }
}
