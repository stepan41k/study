package com.example.pharma;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.IntakeStatus;
import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.Substance;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.databinding.ActivityMedicineDetailBinding;
import com.example.pharma.databinding.ItemConflictBinding;
import com.example.pharma.databinding.ItemIntakeBinding;
import com.example.pharma.domain.Conflict;
import com.example.pharma.domain.RiskReport;
import com.example.pharma.domain.Severity;
import com.example.pharma.notifications.NotificationHelper;
import com.example.pharma.notifications.ReminderScheduler;
import com.example.pharma.ui.MedicineEditorDialog;
import com.example.pharma.ui.ScheduleFormat;
import com.example.pharma.ui.SeverityUi;
import com.example.pharma.ui.UiUtils;
import com.example.pharma.viewmodel.PharmaViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MedicineDetailActivity extends AppCompatActivity {
    public static final String EXTRA_MEDICINE_ID = "medicine_id";

    private static final String PREFS = "pharma_prefs";
    private static final String KEY_PERMISSION_REQUESTED = "notification_permission_requested";

    private ActivityMedicineDetailBinding binding;
    private PharmaViewModel viewModel;
    private int medicineId;
    private MedicineWithSubstances currentMedicine;
    private final List<Substance> substances = new ArrayList<>();
    private List<Intake> intakes = new ArrayList<>();
    private RiskReport riskReport = RiskReport.empty();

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
        medicineId = getIntent().getIntExtra(EXTRA_MEDICINE_ID, -1);
        if (medicineId <= 0) {
            Toast.makeText(this, R.string.medicine_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding = ActivityMedicineDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(PharmaViewModel.class);

        binding.toolbar.setNavigationOnClickListener(view -> finish());
        binding.toolbar.inflateMenu(R.menu.menu_medicine_detail);
        binding.toolbar.setOnMenuItemClickListener(this::onMenuItemClick);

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
        binding.permissionButton.setOnClickListener(view -> requestOrOpenSettings());
        binding.addIntakeButton.setOnClickListener(view -> pickIntakeTime());
    }

    private void observeData() {
        viewModel.getSubstances().observe(this, value -> {
            substances.clear();
            if (value != null) {
                substances.addAll(value);
            }
        });

        viewModel.observeMedicine(medicineId).observe(this, value -> {
            if (value == null) {
                Toast.makeText(this, R.string.medicine_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            currentMedicine = value;
            renderMedicine(value);
        });

        viewModel.getRiskReport().observe(this, value -> {
            riskReport = value == null ? RiskReport.empty() : value;
            renderRisk();
        });

        viewModel.observeIntakes(medicineId).observe(this, value -> {
            intakes = value == null ? new ArrayList<>() : value;
            renderIntakes();
        });
    }

    private void renderMedicine(MedicineWithSubstances item) {
        binding.toolbar.setTitle(item.medicine.name);
        binding.toolbar.setSubtitle(getString(
                R.string.medicine_meta,
                item.medicine.form,
                item.medicine.dosage));
        binding.detailName.setText(item.medicine.name);
        binding.detailMeta.setText(getString(
                R.string.medicine_meta,
                item.medicine.form,
                item.medicine.dosage));

        binding.headerIconContainer.setBackgroundResource(R.drawable.bg_circle_brand);
        binding.detailSubstances.removeAllViews();
        if (item.substances.isEmpty()) {
            com.google.android.material.chip.Chip chip =
                    new com.google.android.material.chip.Chip(this);
            chip.setText(R.string.medicine_substances_empty);
            chip.setClickable(false);
            chip.setCheckable(false);
            binding.detailSubstances.addView(chip);
        } else {
            for (Substance substance : item.substances) {
                com.google.android.material.chip.Chip chip =
                        new com.google.android.material.chip.Chip(this);
                chip.setText(substance.name);
                chip.setClickable(false);
                chip.setCheckable(false);
                chip.setChipMinHeight(UiUtils.dp(this, 32));
                binding.detailSubstances.addView(chip);
            }
        }
    }

    private void renderRisk() {
        List<Conflict> conflicts = riskReport.conflictsFor(medicineId);
        Severity severity = riskReport.highestSeverityFor(medicineId);
        int color = SeverityUi.color(this, severity);

        binding.detailRiskIcon.setImageResource(SeverityUi.iconRes(severity));
        binding.detailRiskIcon.setImageTintList(ColorStateList.valueOf(color));
        binding.detailRiskIcon.setBackground(SeverityUi.circleBackground(this, severity));
        binding.detailRiskMeter.setSeverity(severity);

        if (conflicts.isEmpty()) {
            binding.detailRiskSubtitle.setText(R.string.conflicts_empty);
            binding.detailRiskCounts.setVisibility(View.GONE);
            binding.detailConflictsEmpty.setVisibility(View.VISIBLE);
            binding.detailConflicts.setVisibility(View.GONE);
            binding.detailConflicts.removeAllViews();
            return;
        }

        binding.detailRiskSubtitle.setText(
                getString(R.string.risk_card_subtitle_risk, conflicts.size()));
        binding.detailRiskCounts.setText(getString(
                R.string.risk_card_counts,
                countSeverity(conflicts, Severity.HIGH),
                countSeverity(conflicts, Severity.MODERATE),
                countSeverity(conflicts, Severity.LOW)));
        binding.detailRiskCounts.setVisibility(View.VISIBLE);
        binding.detailConflictsEmpty.setVisibility(View.GONE);
        binding.detailConflicts.setVisibility(View.VISIBLE);
        binding.detailConflicts.removeAllViews();

        for (Conflict conflict : conflicts) {
            ItemConflictBinding item = ItemConflictBinding.inflate(
                    getLayoutInflater(),
                    binding.detailConflicts,
                    false);
            bindConflict(item, conflict);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = UiUtils.dp(this, 8);
            binding.detailConflicts.addView(item.getRoot(), params);
        }
    }

    private void bindConflict(ItemConflictBinding item, Conflict conflict) {
        Severity severity = conflict.severity();
        int color = SeverityUi.color(this, severity);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(UiUtils.dp(this, 14));
        background.setColor(SeverityUi.backgroundColor(this, severity));
        item.conflictRoot.setBackground(background);
        item.conflictIcon.setImageResource(SeverityUi.iconRes(severity));
        item.conflictIcon.setImageTintList(ColorStateList.valueOf(color));
        item.conflictSeverity.setText(SeverityUi.label(this, severity));
        item.conflictSeverity.setTextColor(color);
        item.conflictSeverity.setBackground(SeverityUi.badgeBackground(this, severity));
        item.conflictTitle.setText(getString(
                R.string.conflict_pair,
                conflict.medicineAName(),
                conflict.medicineBName()));
        item.conflictDescription.setText(conflict.rule().description);
        item.conflictRecommendation.setText(conflict.rule().recommendation);
    }

    private int countSeverity(List<Conflict> conflicts, Severity severity) {
        int count = 0;
        for (Conflict conflict : conflicts) {
            if (conflict.severity() == severity) {
                count++;
            }
        }
        return count;
    }

    private void renderIntakes() {
        binding.intakesContainer.removeAllViews();
        binding.intakesEmpty.setVisibility(intakes.isEmpty() ? View.VISIBLE : View.GONE);

        for (Intake intake : intakes) {
            ItemIntakeBinding item = ItemIntakeBinding.inflate(
                    getLayoutInflater(),
                    binding.intakesContainer,
                    false);
            bindIntake(item, intake);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = UiUtils.dp(this, 6);
            binding.intakesContainer.addView(item.getRoot(), params);
        }
    }

    private void bindIntake(ItemIntakeBinding item, Intake intake) {
        item.intakeTime.setText(ScheduleFormat.format(this, intake.scheduledAt));
        item.intakeDose.setText(getString(R.string.intake_dose, intake.dose));

        if (intake.status == IntakeStatus.TAKEN) {
            bindingStatus(
                    item,
                    R.string.intake_taken_at,
                    intake.takenAt > 0
                            ? ScheduleFormat.time(this, intake.takenAt)
                            : ScheduleFormat.time(this, intake.scheduledAt),
                    R.color.risk_low,
                    R.drawable.ic_check_circle);
            item.takeButton.setVisibility(View.GONE);
        } else if (intake.status == IntakeStatus.SKIPPED) {
            item.intakeStatus.setText(R.string.intake_skipped);
            item.intakeStatus.setTextColor(ContextCompat.getColor(
                    this, R.color.on_surface_variant));
            item.intakeIcon.setImageResource(R.drawable.ic_schedule);
            item.intakeIcon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.on_surface_variant)));
            item.takeButton.setVisibility(View.GONE);
        } else if (ScheduleFormat.isPast(intake.scheduledAt)) {
            item.intakeStatus.setText(R.string.intake_overdue);
            item.intakeStatus.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
            item.intakeIcon.setImageResource(R.drawable.ic_warning);
            item.intakeIcon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.risk_high)));
            item.takeButton.setVisibility(View.VISIBLE);
        } else {
            item.intakeStatus.setText(R.string.intake_planned);
            item.intakeStatus.setTextColor(ContextCompat.getColor(
                    this, R.color.brand_primary));
            item.intakeIcon.setImageResource(R.drawable.ic_schedule);
            item.intakeIcon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.brand_primary)));
            item.takeButton.setVisibility(View.VISIBLE);
        }

        item.takeButton.setOnClickListener(view -> {
            viewModel.markTaken(intake);
            Snackbar.make(
                            binding.getRoot(),
                            getString(
                                    R.string.intake_mark_taken_done,
                                    ScheduleFormat.format(this, intake.scheduledAt)),
                            Snackbar.LENGTH_SHORT)
                    .show();
        });

        item.deleteButton.setOnClickListener(view -> confirmDeleteIntake(intake));
    }

    private void bindingStatus(ItemIntakeBinding item,
                               int textRes,
                               String time,
                               int colorRes,
                               int iconRes) {
        int color = ContextCompat.getColor(this, colorRes);
        item.intakeStatus.setText(getString(textRes, time));
        item.intakeStatus.setTextColor(color);
        item.intakeIcon.setImageResource(iconRes);
        item.intakeIcon.setImageTintList(ColorStateList.valueOf(color));
    }

    private void pickIntakeTime() {
        if (currentMedicine == null) {
            return;
        }
        Calendar now = Calendar.getInstance();
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    Calendar target = Calendar.getInstance();
                    target.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    target.set(Calendar.MINUTE, minute);
                    target.set(Calendar.SECOND, 0);
                    target.set(Calendar.MILLISECOND, 0);
                    if (target.getTimeInMillis() <= System.currentTimeMillis()) {
                        target.add(Calendar.DAY_OF_YEAR, 1);
                    }
                    long scheduledAt = target.getTimeInMillis();
                    String dose = TextUtils.isEmpty(currentMedicine.medicine.dosage)
                            ? getString(R.string.medicine_dosage_default)
                            : currentMedicine.medicine.dosage;
                    viewModel.addIntake(
                            currentMedicine.medicine,
                            scheduledAt,
                            dose,
                            id -> Snackbar.make(
                                            binding.getRoot(),
                                            getString(
                                                    R.string.intake_added,
                                                    ScheduleFormat.format(this, scheduledAt)),
                                            Snackbar.LENGTH_LONG)
                                    .show());
                    requestNotificationPermissionIfNeeded();
                },
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                true);
        dialog.setTitle(R.string.intake_time_title);
        dialog.show();
    }

    private void confirmDeleteIntake(Intake intake) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.intake_delete_title)
                .setMessage(getString(
                        R.string.intake_delete_message,
                        ScheduleFormat.format(this, intake.scheduledAt)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.deleteIntake(intake, () ->
                                Snackbar.make(
                                                binding.getRoot(),
                                                R.string.intake_deleted,
                                                Snackbar.LENGTH_SHORT)
                                        .show()))
                .show();
    }

    private boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() == R.id.action_edit) {
            openEditor();
            return true;
        }
        if (item.getItemId() == R.id.action_delete) {
            confirmDeleteMedicine();
            return true;
        }
        if (item.getItemId() == R.id.action_test_notification) {
            testNotification();
            return true;
        }
        return false;
    }

    private void openEditor() {
        if (currentMedicine == null) {
            return;
        }
        if (substances.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.risk_no_data, Snackbar.LENGTH_SHORT).show();
            return;
        }
        MedicineEditorDialog.show(this, currentMedicine, substances, (medicine, ids) ->
                viewModel.updateMedicine(medicine, ids, () ->
                        Snackbar.make(
                                        binding.getRoot(),
                                        R.string.medicine_saved,
                                        Snackbar.LENGTH_SHORT)
                                .show()));
    }

    private void confirmDeleteMedicine() {
        if (currentMedicine == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(
                        R.string.medicine_delete_title,
                        currentMedicine.medicine.name))
                .setMessage(R.string.medicine_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.deleteMedicine(currentMedicine.medicine.id, () -> {
                            Snackbar.make(
                                            binding.getRoot(),
                                            R.string.medicine_deleted,
                                            Snackbar.LENGTH_SHORT)
                                    .show();
                            finish();
                        }))
                .show();
    }

    private void testNotification() {
        if (currentMedicine == null) {
            return;
        }
        Medicine medicine = currentMedicine.medicine;
        ReminderScheduler.scheduleTest(this, medicine);
        Snackbar.make(
                        binding.getRoot(),
                        R.string.schedule_test_started,
                        Snackbar.LENGTH_LONG)
                .show();
        requestNotificationPermissionIfNeeded();
    }

    private void updatePermissionBanner() {
        boolean visible = !NotificationHelper.canPostNotifications(this);
        binding.permissionBanner.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
            if (!preferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) {
                preferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply();
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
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
