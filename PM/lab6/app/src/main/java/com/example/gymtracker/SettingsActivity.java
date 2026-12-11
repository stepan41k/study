package com.example.gymtracker;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.example.gymtracker.cleanup.CleanupScheduler;
import com.example.gymtracker.cleanup.CleanupSettings;
import com.example.gymtracker.databinding.ActivitySettingsBinding;
import com.example.gymtracker.notifications.NotificationHelper;
import com.example.gymtracker.viewmodel.GymViewModel;

import java.util.Locale;

/** Настройки: срок хранения, автоочистка, экспорт CSV, демо-данные. */
public class SettingsActivity extends AppCompatActivity {
    private ActivitySettingsBinding binding;
    private GymViewModel viewModel;
    private int retentionDays = 30;
    private int oldCount;
    private LiveData<Integer> oldCountLiveData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(GymViewModel.class);

        boolean auto = CleanupSettings.get(this).isAutoEnabled();
        binding.autoSwitch.setChecked(auto);
        binding.autoSummary.setText(auto ? R.string.settings_auto : R.string.search_none);
        binding.autoSwitch.setOnCheckedChangeListener((button, checked) -> {
            CleanupSettings.get(this).setAutoEnabled(checked);
            if (checked) {
                CleanupScheduler.schedule(this);
            } else {
                CleanupScheduler.cancel(this);
            }
            binding.autoSummary.setText(checked ? R.string.settings_auto : R.string.search_none);
        });

        setupRetentionChips();
        observeOldRecords(retentionDays);
        observePendingWarning();
        refreshNotificationStatus();

        binding.deleteNowButton.setOnClickListener(v -> confirmCleanupNow());
        binding.loadDemoButton.setOnClickListener(v ->
                viewModel.seedDemo(() -> Toast.makeText(this, R.string.demo_loaded, Toast.LENGTH_SHORT).show()));
        binding.exportCsvButton.setOnClickListener(v -> exportCsv());
        binding.clearAllButton.setOnClickListener(v -> confirmClearAll());
        binding.notifyButton.setOnClickListener(v -> openNotificationSettings());
        binding.versionText.setText(getString(R.string.settings_version, "1.0"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshNotificationStatus();
        observePendingWarning();
    }

    private void setupRetentionChips() {
        int[] values = {7, 30, 90, 365};
        binding.retentionChips.removeAllViews();
        binding.retentionChips.setSingleSelection(true);
        retentionDays = CleanupSettings.get(this).getRetentionDays();
        int checkedId = View.NO_ID;
        for (int value : values) {
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(this);
            chip.setId(View.generateViewId());
            chip.setCheckable(true);
            chip.setText(value == 365 ? "1 год" : String.format(Locale.getDefault(), "%d дн.", value));
            chip.setTag(value);
            if (value == retentionDays) {
                chip.setChecked(true);
                checkedId = chip.getId();
            }
            binding.retentionChips.addView(chip);
        }
        if (checkedId == View.NO_ID && binding.retentionChips.getChildCount() > 1) {
            ((com.google.android.material.chip.Chip) binding.retentionChips.getChildAt(1)).setChecked(true);
            retentionDays = 30;
        }
        binding.retentionChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View chip = group.findViewById(checkedIds.get(0));
            if (chip != null && chip.getTag() instanceof Integer) {
                retentionDays = (Integer) chip.getTag();
                CleanupSettings.get(this).setRetentionDays(retentionDays);
                CleanupScheduler.schedule(this);
                updateRetentionInfo();
                observeOldRecords(retentionDays);
            }
        });
        updateRetentionInfo();
    }

    private void observeOldRecords(int days) {
        if (oldCountLiveData != null) {
            oldCountLiveData.removeObservers(this);
        }
        oldCountLiveData = viewModel.getOldRecordCount(days);
        oldCountLiveData.observe(this, count -> {
            oldCount = count == null ? 0 : count;
            binding.previewInfo.setText(getString(R.string.settings_preview, oldCount));
        });
    }

    private void observePendingWarning() {
        CleanupSettings settings = CleanupSettings.get(this);
        if (settings.isPendingWarning()) {
            binding.pendingWarningText.setVisibility(View.VISIBLE);
            binding.pendingWarningText.setText(getString(R.string.cleanup_banner,
                    settings.getPendingCount(), settings.getRetentionDays()));
        } else {
            binding.pendingWarningText.setVisibility(View.GONE);
        }
    }

    private void updateRetentionInfo() {
        binding.retentionInfo.setText(getString(R.string.settings_retention_info, retentionDays));
    }

    private void confirmCleanupNow() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_cleanup_confirm_title)
                .setMessage(getString(R.string.settings_cleanup_confirm_message, oldCount, retentionDays))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.cleanupNow(retentionDays, deleted -> {
                            Toast.makeText(this, getString(R.string.settings_preview, deleted), Toast.LENGTH_SHORT).show();
                            observePendingWarning();
                            observeOldRecords(retentionDays);
                        }))
                .show();
    }

    private void exportCsv() {
        viewModel.exportCsv(file -> {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, getString(R.string.settings_export)));
        });
    }

    private void confirmClearAll() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_clear)
                .setMessage(R.string.equipment_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.clearAll(() -> Toast.makeText(this, R.string.equipment_deleted, Toast.LENGTH_SHORT).show()))
                .show();
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.parse("package:" + getPackageName()));
        }
        startActivity(intent);
    }

    private void refreshNotificationStatus() {
        if (NotificationHelper.canPostNotifications(this)) {
            binding.notifyStatus.setText(R.string.settings_auto);
            binding.notifyButton.setVisibility(View.GONE);
        } else {
            binding.notifyStatus.setText(R.string.settings_notify_status);
            binding.notifyButton.setVisibility(View.VISIBLE);
        }
    }
}

