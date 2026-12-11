package com.example.gymtracker;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.gymtracker.cleanup.CleanupSettings;
import com.example.gymtracker.data.entity.Equipment;
import com.example.gymtracker.data.entity.MuscleGroup;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;
import com.example.gymtracker.databinding.ActivityMainBinding;
import com.example.gymtracker.databinding.DialogAddSetBinding;
import com.example.gymtracker.databinding.DialogEquipmentBinding;
import com.example.gymtracker.ui.EquipmentAdapter;
import com.example.gymtracker.ui.VolumeChartView;
import com.example.gymtracker.util.UiFormat;
import com.example.gymtracker.viewmodel.DailyPoint;
import com.example.gymtracker.viewmodel.Dashboard;
import com.example.gymtracker.viewmodel.GymViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Главный экран: поиск, фильтр, сводка, список тренажёров. */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private GymViewModel viewModel;
    private EquipmentAdapter adapter;
    private int equipmentCount;
    private boolean muscleFilterSet;
    private String[] muscleCodes = new String[0];

    private Uri pendingPhotoUri;
    private android.widget.ImageView pendingPhotoPreview;

    private final ActivityResultLauncher<PickVisualMediaRequest> photoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    pendingPhotoUri = uri;
                    if (pendingPhotoPreview != null) {
                        pendingPhotoPreview.setVisibility(View.VISIBLE);
                        pendingPhotoPreview.setImageURI(uri);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setTitle(R.string.app_name);
        binding.toolbar.inflateMenu(R.menu.main_menu);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        viewModel = new ViewModelProvider(this).get(GymViewModel.class);
        adapter = new EquipmentAdapter(item -> openDetail(item.equipmentId), item -> openAddSetDialog(item.equipmentId));
        binding.equipmentRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.equipmentRecycler.setAdapter(adapter);

        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setSearchQuery(s == null ? "" : s.toString().trim());
                renderEmptyState();
            }
        });

        binding.addSetFab.setOnClickListener(v -> openAddSetDialog(-1));
        binding.resetFiltersButton.setOnClickListener(v -> {
            binding.searchInput.setText("");
            viewModel.setSearchQuery("");
            viewModel.setMuscleFilter("");
            muscleFilterSet = false;
            if (binding.muscleChips.getChildCount() > 0) {
                ((com.google.android.material.chip.Chip) binding.muscleChips.getChildAt(0)).setChecked(true);
            }
            renderEmptyState();
        });
        binding.emptyAddButton.setOnClickListener(v -> openEquipmentEditor());
        binding.emptyDemoButton.setOnClickListener(v -> viewModel.seedDemo(() ->
                Toast.makeText(this, R.string.demo_loaded, Toast.LENGTH_SHORT).show()));
        binding.cleanupBannerAction.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        observeData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCleanupBanner();
    }

    private void observeData() {
        viewModel.getMuscleGroups().observe(this, this::setupMuscleChips);
        viewModel.getEquipmentCount().observe(this, count -> {
            equipmentCount = count == null ? 0 : count;
            binding.sectionEquipment.setText(getString(R.string.section_equipment, equipmentCount));
            renderEmptyState();
        });
        viewModel.getEquipmentList().observe(this, this::renderEquipmentList);
        viewModel.getDashboard().observe(this, this::renderDashboard);
    }

    private void setupMuscleChips(List<String> codes) {
        List<String> all = new ArrayList<>();
        all.add("");
        if (codes != null) all.addAll(codes);
        muscleCodes = all.toArray(new String[0]);

        binding.muscleChips.removeAllViews();
        binding.muscleChips.setSingleSelection(true);
        for (int i = 0; i < muscleCodes.length; i++) {
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(this);
            chip.setId(View.generateViewId());
            chip.setCheckable(true);
            if (i == 0) {
                chip.setText(R.string.search_none);
                chip.setChecked(true);
            } else {
                MuscleGroup group = MuscleGroup.fromCode(muscleCodes[i]);
                chip.setText(group != null ? group.title : muscleCodes[i]);
            }
            final int index = i;
            chip.setTag(muscleCodes[i]);
            binding.muscleChips.addView(chip);
        }
        binding.muscleChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            String selected = "";
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);
                View chip = group.findViewById(checkedId);
                if (chip != null && chip.getTag() instanceof String) {
                    selected = (String) chip.getTag();
                }
            }
            muscleFilterSet = !selected.isEmpty();
            viewModel.setMuscleFilter(selected);
            renderEmptyState();
        });
    }

    private void renderEmptyState() {
        boolean hasData = equipmentCount > 0;
        boolean searchActive = !binding.searchInput.getText().toString().trim().isEmpty() || muscleFilterSet;
        if (!hasData) {
            binding.emptyDataView.setVisibility(View.VISIBLE);
            binding.emptySearchView.setVisibility(View.GONE);
            binding.equipmentRecycler.setVisibility(View.GONE);
            return;
        }
        if (searchActive && adapter.getItemCount() == 0) {
            binding.emptySearchView.setVisibility(View.VISIBLE);
            binding.emptyDataView.setVisibility(View.GONE);
            binding.equipmentRecycler.setVisibility(View.GONE);
            String q = binding.searchInput.getText().toString().trim();
            String mg = "";
            // find selected chip label
            binding.searchNoneMessage.setText(getString(R.string.search_none_message, q, mg));
            return;
        }
        binding.emptyDataView.setVisibility(View.GONE);
        binding.emptySearchView.setVisibility(View.GONE);
        binding.equipmentRecycler.setVisibility(View.VISIBLE);
    }

    private void renderEquipmentList(List<EquipmentWithMaxSet> list) {
        adapter.submitList(list);
        binding.sectionEquipment.setText(getString(R.string.section_equipment, list == null ? 0 : list.size()));
        renderEmptyState();
    }

    private void renderDashboard(Dashboard dashboard) {
        if (dashboard == null || dashboard.today == null) {
            return;
        }
        binding.todayValue.setText(UiFormat.volume(dashboard.today.totalVolume));
        binding.todayLabel.setText(R.string.dash_today_label);
        float weekVolume = 0f;
        for (DailyPoint point : dashboard.daily) {
            weekVolume += point.volume;
        }
        binding.weekValue.setText(UiFormat.volume(weekVolume));
        binding.weekLabel.setText(R.string.dash_week_label);
        binding.prValue.setText(String.valueOf(dashboard.todayPrCount));
        binding.prLabel.setText(R.string.dash_pr_label);
        if (dashboard.topGroup != null) {
            MuscleGroup group = MuscleGroup.fromCode(dashboard.topGroup.muscleGroup);
            binding.groupValue.setText(group != null ? group.title : dashboard.topGroup.muscleGroup);
        } else {
            binding.groupValue.setText(R.string.search_none);
        }
        binding.groupLabel.setText(R.string.dash_group_label);

        List<VolumeChartView.ChartPoint> chartPoints = new ArrayList<>();
        for (DailyPoint point : dashboard.daily) {
            final DailyPoint p = point;
            chartPoints.add(new VolumeChartView.ChartPoint() {
                @Override public String getLabel() { return UiFormat.dayShort(p.day); }
                @Override public float getValue() { return p.volume; }
            });
        }
        binding.dailyChart.setData(chartPoints);
    }

    private void openDetail(int equipmentId) {
        Intent intent = new Intent(this, EquipmentDetailActivity.class);
        intent.putExtra(EquipmentDetailActivity.EXTRA_EQUIPMENT_ID, equipmentId);
        startActivity(intent);
    }

    private void openEquipmentEditor() {
        DialogEquipmentBinding b = DialogEquipmentBinding.inflate(getLayoutInflater());
        final int[] selected = {0};
        b.muscleChips.setSingleSelection(true);
        for (int i = 0; i < MuscleGroup.values().length; i++) {
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(this);
            chip.setId(View.generateViewId());
            chip.setCheckable(true);
            chip.setText(MuscleGroup.values()[i].title);
            chip.setTag(i);
            if (i == 0) chip.setChecked(true);
            b.muscleChips.addView(chip);
        }
        b.muscleChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                View chip = group.findViewById(checkedIds.get(0));
                if (chip != null && chip.getTag() instanceof Integer) {
                    selected[0] = (Integer) chip.getTag();
                }
            }
        });
        AlertDialog dialog = new AlertDialog.Builder(this).setView(b.getRoot()).create();
        b.cancelButton.setText(R.string.cancel);
        b.saveButton.setText(R.string.equipment_added);
        b.cancelButton.setOnClickListener(v -> dialog.dismiss());
        b.saveButton.setOnClickListener(v -> {
            String name = b.nameInput.getText() == null ? "" : b.nameInput.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, R.string.equipment_name_required, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.addEquipment(name, MuscleGroup.values()[selected[0]].code, id -> {
                Toast.makeText(this, R.string.equipment_added, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private void openAddSetDialog(int equipmentId) {
        final int[] targetId = {equipmentId};
        if (targetId[0] < 0) {
            targetId[0] = viewModel.getRepository().lastEquipmentId();
        }
        // If still unknown, pick first equipment from current list
        if (targetId[0] < 0) {
            List<EquipmentWithMaxSet> list = viewModel.getEquipmentList().getValue();
            if (list != null && !list.isEmpty()) {
                targetId[0] = list.get(0).equipmentId;
            }
        }
        if (targetId[0] < 0) {
            Toast.makeText(this, R.string.empty_add, Toast.LENGTH_SHORT).show();
            openEquipmentEditor();
            return;
        }

        DialogAddSetBinding b = DialogAddSetBinding.inflate(getLayoutInflater());
        b.equipmentName.setText(getString(R.string.add_set_for, findEquipmentName(targetId[0])));
        b.attachPhotoButton.setText(R.string.add_set_attachment);
        b.cancelButton.setText(R.string.cancel);
        b.saveButton.setText(R.string.add_set_save);
        pendingPhotoUri = null;
        pendingPhotoPreview = b.photoPreview;
        b.attachPhotoButton.setOnClickListener(v -> launchPhotoPicker());
        AlertDialog dialog = new AlertDialog.Builder(this).setView(b.getRoot()).create();
        b.cancelButton.setOnClickListener(v -> dialog.dismiss());
        b.saveButton.setOnClickListener(v -> {
            float weight = parseFloat(b.weightInput.getText() == null ? "" : b.weightInput.getText().toString());
            int reps = parseInt(b.repsInput.getText() == null ? "" : b.repsInput.getText().toString());
            if (weight <= 0 || reps <= 0) {
                Toast.makeText(this, R.string.add_set_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.addSet(targetId[0], weight, reps, pendingPhotoUri, (id, isPr) -> {
                pendingPhotoUri = null;
                pendingPhotoPreview = null;
                Toast.makeText(this, isPr ? R.string.item_pr_today : R.string.add_set_save, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });
        dialog.show();

        viewModel.loadPrefill(targetId[0], (weightKg, reps) -> runOnUiThread(() -> {
            if (weightKg > 0) b.weightInput.setText(String.valueOf(weightKg));
            if (reps > 0) b.repsInput.setText(String.valueOf(reps));
            updateVolumePreview(b);
        }));

        TextWatcher watcher = new SimpleTextWatcher() {
            @Override public void afterTextChanged(Editable s) { updateVolumePreview(b); }
        };
        b.weightInput.addTextChangedListener(watcher);
        b.repsInput.addTextChangedListener(watcher);
    }

    private void launchPhotoPicker() {
        photoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private String findEquipmentName(int equipmentId) {
        List<EquipmentWithMaxSet> all = viewModel.getEquipmentList().getValue();
        if (all != null) {
            for (EquipmentWithMaxSet item : all) {
                if (item.equipmentId == equipmentId) return item.name;
            }
        }
        return String.valueOf(equipmentId);
    }

    private float parseFloat(String text) {
        try { return Float.parseFloat(text.trim().replace(',', '.')); } catch (Exception e) { return 0f; }
    }

    private int parseInt(String text) {
        try { return Integer.parseInt(text.trim()); } catch (Exception e) { return 0; }
    }

    private void updateVolumePreview(DialogAddSetBinding b) {
        float weight = parseFloat(b.weightInput.getText() == null ? "" : b.weightInput.getText().toString());
        int reps = parseInt(b.repsInput.getText() == null ? "" : b.repsInput.getText().toString());
        if (weight > 0 && reps > 0) {
            b.volumePreview.setText(getString(R.string.add_set_volume,
                    String.format(Locale.getDefault(), "%,.1f кг", weight * reps)));
        } else {
            b.volumePreview.setText("");
        }
    }

    private void refreshCleanupBanner() {
        CleanupSettings settings = CleanupSettings.get(this);
        if (settings.isPendingWarning()) {
            binding.cleanupBanner.setVisibility(View.VISIBLE);
            binding.cleanupBannerText.setText(getString(R.string.cleanup_banner,
                    settings.getPendingCount(), settings.getRetentionDays()));
        } else {
            binding.cleanupBanner.setVisibility(View.GONE);
        }
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
    }
}

