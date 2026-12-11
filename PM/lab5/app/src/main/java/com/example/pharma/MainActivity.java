package com.example.pharma;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Menu;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.pharma.data.entity.Substance;
import com.example.pharma.data.relation.IntakeWithMedicine;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.databinding.ActivityMainBinding;
import com.example.pharma.domain.RiskReport;
import com.example.pharma.domain.Severity;
import com.example.pharma.notifications.NotificationHelper;
import com.example.pharma.ui.MedicineAdapter;
import com.example.pharma.ui.MedicineEditorDialog;
import com.example.pharma.ui.ScheduleFormat;
import com.example.pharma.ui.SeverityUi;
import com.example.pharma.viewmodel.PharmaViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements MedicineAdapter.Listener {
    private static final String PREFS = "pharma_prefs";
    private static final String KEY_PERMISSION_REQUESTED = "notification_permission_requested";

    private ActivityMainBinding binding;
    private PharmaViewModel viewModel;
    private MedicineAdapter adapter;
    private final List<Substance> substances = new ArrayList<>();
    private List<MedicineWithSubstances> medicines = new ArrayList<>();
    private RiskReport riskReport = RiskReport.empty();
    private IntakeWithMedicine nextIntake;
    private int plannedCount;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        updatePermissionBanner();
                        if (!granted) {
                            Snackbar.make(
                                            binding.getRoot(),
                                            R.string.notification_permission_denied,
                                            Snackbar.LENGTH_LONG)
                                    .setAction(
                                            R.string.notification_permission_settings,
                                            view -> openNotificationSettings())
                                    .show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(PharmaViewModel.class);
        adapter = new MedicineAdapter(this);
        binding.medicineList.setLayoutManager(new LinearLayoutManager(this));
        binding.medicineList.setAdapter(adapter);

        setupListeners();
        observeData();
        updatePermissionBanner();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionBanner();
    }

    private void setupListeners() {
        binding.addMedicineFab.setOnClickListener(view -> openEditor(null));
        binding.emptyAddButton.setOnClickListener(view -> openEditor(null));
        binding.emptyDemoButton.setOnClickListener(view -> {
            binding.emptyDemoButton.setEnabled(false);
            viewModel.seedDemo(() -> {
                binding.emptyDemoButton.setEnabled(true);
                Snackbar.make(binding.getRoot(), R.string.demo_loaded, Snackbar.LENGTH_LONG)
                        .show();
            });
        });
        binding.permissionButton.setOnClickListener(view -> requestOrOpenSettings());
    }

    private void observeData() {
        viewModel.getSubstances().observe(this, value -> {
            substances.clear();
            if (value != null) {
                substances.addAll(value);
            }
        });

        viewModel.getMedicines().observe(this, value -> {
            medicines = value == null ? new ArrayList<>() : value;
            renderListState();
        });

        viewModel.getRiskReport().observe(this, value -> {
            riskReport = value == null ? RiskReport.empty() : value;
            renderRisk();
            adapter.setData(medicines, riskReport);
        });

        viewModel.observeNextIntake().observe(this, value -> {
            nextIntake = value;
            renderSchedule();
        });

        viewModel.observePlannedCount().observe(this, value -> {
            plannedCount = value == null ? 0 : value;
            renderSchedule();
        });
    }

    private void renderListState() {
        boolean empty = medicines.isEmpty();
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.medicineList.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.addMedicineFab.setVisibility(empty ? View.GONE : View.VISIBLE);
        adapter.setData(medicines, riskReport);
    }

    private void renderRisk() {
        Severity severity = riskReport.highestSeverity();
        int color = SeverityUi.color(this, severity);
        binding.riskIcon.setImageResource(SeverityUi.iconRes(severity));
        binding.riskIcon.setImageTintList(android.content.res.ColorStateList.valueOf(color));
        binding.riskIcon.setBackground(SeverityUi.circleBackground(this, severity));
        binding.riskMeter.setSeverity(severity);

        if (riskReport.medicineCount() == 0) {
            binding.riskTitle.setText(R.string.risk_card_title);
            binding.riskSubtitle.setText(R.string.risk_card_subtitle_empty);
            binding.riskCounts.setVisibility(View.GONE);
            return;
        }

        if (!riskReport.hasConflicts()) {
            binding.riskTitle.setText(R.string.risk_card_title);
            binding.riskSubtitle.setText(R.string.risk_card_subtitle_ok);
            binding.riskCounts.setText(getString(
                    R.string.risk_card_medicines,
                    riskReport.medicineCount()));
            binding.riskCounts.setVisibility(View.VISIBLE);
            return;
        }

        binding.riskTitle.setText(SeverityUi.label(this, severity));
        binding.riskSubtitle.setText(getString(
                R.string.risk_card_subtitle_risk,
                riskReport.conflicts().size()));
        binding.riskCounts.setText(getString(
                R.string.risk_card_counts,
                riskReport.count(Severity.HIGH),
                riskReport.count(Severity.MODERATE),
                riskReport.count(Severity.LOW)));
        binding.riskCounts.setVisibility(View.VISIBLE);
    }

    private void renderSchedule() {
        if (nextIntake == null) {
            binding.nextIntakeValue.setText(R.string.next_intake_none);
        } else {
            binding.nextIntakeValue.setText(getString(
                    R.string.next_intake_value,
                    ScheduleFormat.format(this, nextIntake.intake.scheduledAt),
                    nextIntake.medicine.name));
        }
        binding.nextIntakeCount.setText(getString(
                R.string.next_intake_count,
                plannedCount));
    }

    @Override
    public void onOpen(MedicineWithSubstances medicine) {
        Intent intent = new Intent(this, MedicineDetailActivity.class);
        intent.putExtra(MedicineDetailActivity.EXTRA_MEDICINE_ID, medicine.medicine.id);
        startActivity(intent);
    }

    @Override
    public void onMenu(MedicineWithSubstances medicine, View anchor) {
        androidx.appcompat.widget.PopupMenu popup =
                new androidx.appcompat.widget.PopupMenu(this, anchor);
        popup.getMenu().add(Menu.NONE, 1, 0, R.string.edit_medicine);
        popup.getMenu().add(Menu.NONE, 2, 1, R.string.delete_medicine);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                openEditor(medicine);
                return true;
            }
            if (item.getItemId() == 2) {
                confirmDelete(medicine);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void openEditor(MedicineWithSubstances existing) {
        if (substances.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.risk_no_data, Snackbar.LENGTH_SHORT).show();
            return;
        }
        MedicineEditorDialog.show(this, existing, substances, (medicine, substanceIds) -> {
            if (existing == null) {
                viewModel.addMedicine(medicine, substanceIds, id ->
                        Snackbar.make(
                                        binding.getRoot(),
                                        R.string.medicine_added,
                                        Snackbar.LENGTH_SHORT)
                                .show());
            } else {
                viewModel.updateMedicine(medicine, substanceIds, () ->
                        Snackbar.make(
                                        binding.getRoot(),
                                        R.string.medicine_saved,
                                        Snackbar.LENGTH_SHORT)
                                .show());
            }
        });
    }

    private void confirmDelete(MedicineWithSubstances item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.medicine_delete_title, item.medicine.name))
                .setMessage(R.string.medicine_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.deleteMedicine(item.medicine.id, () ->
                                Snackbar.make(
                                                binding.getRoot(),
                                                R.string.medicine_deleted,
                                                Snackbar.LENGTH_SHORT)
                                        .show()))
                .show();
    }

    private void updatePermissionBanner() {
        boolean visible = !NotificationHelper.canPostNotifications(this);
        binding.permissionBanner.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void requestOrOpenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
            if (!preferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) {
                preferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply();
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        openNotificationSettings();
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
        }
        startActivity(intent);
    }
}
