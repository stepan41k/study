package com.example.gymtracker;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.gymtracker.data.entity.MuscleGroup;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;
import com.example.gymtracker.data.projection.WorkoutSetWithEquipmentName;
import com.example.gymtracker.databinding.ActivityDetailBinding;
import com.example.gymtracker.databinding.DialogAddSetBinding;
import com.example.gymtracker.ui.HistoryAdapter;
import com.example.gymtracker.util.UiFormat;
import com.example.gymtracker.viewmodel.GymViewModel;

import java.util.List;

/** Экран тренажёра: статистика и история подходов. */
public class EquipmentDetailActivity extends AppCompatActivity {
    public static final String EXTRA_EQUIPMENT_ID = "extra_equipment_id";

    private ActivityDetailBinding binding;
    private GymViewModel viewModel;
    private HistoryAdapter adapter;
    private int equipmentId;
    private Uri pendingPhotoUri;
    private android.widget.ImageView pendingPhotoPreview;

    private final ActivityResultLauncher<PickVisualMediaRequest> photoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    pendingPhotoUri = uri;
                    if (pendingPhotoPreview != null) {
                        pendingPhotoPreview.setVisibility(android.view.View.VISIBLE);
                        pendingPhotoPreview.setImageURI(uri);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(GymViewModel.class);
        equipmentId = getIntent().getIntExtra(EXTRA_EQUIPMENT_ID, -1);

        adapter = new HistoryAdapter(this::confirmDeleteSet);
        binding.historyRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.historyRecycler.setAdapter(adapter);

        binding.addSetFab.setOnClickListener(v -> openAddSetDialog());
        observeData();
    }

    private void observeData() {
        viewModel.getEquipmentById(equipmentId).observe(this, equipment -> {
            if (equipment != null) {
                binding.toolbar.setTitle(equipment.name);
                binding.detailName.setText(equipment.name);
                MuscleGroup group = MuscleGroup.fromCode(equipment.muscleGroup);
                binding.detailMuscle.setText(group != null ? group.title : equipment.muscleGroup);
            }
        });

        viewModel.getEquipmentList().observe(this, this::renderEquipment);

        viewModel.getRepository().observeHistoryForEquipment(equipmentId)
                .observe(this, history -> {
                    adapter.submitList(history);
                    int count = history == null ? 0 : history.size();
                    binding.historySection.setText(getString(R.string.history_title, count));
                    binding.detailEmptyView.setVisibility(count == 0 ? android.view.View.VISIBLE : android.view.View.GONE);
                    binding.historyRecycler.setVisibility(count == 0 ? android.view.View.GONE : android.view.View.VISIBLE);
                });
    }

    private void renderEquipment(List<EquipmentWithMaxSet> list) {
        if (list == null) return;
        for (EquipmentWithMaxSet item : list) {
            if (item.equipmentId != equipmentId) continue;
            if (item.maxWeightKg == null) {
                binding.detailPrValue.setText("-");
            } else {
                binding.detailPrValue.setText(getString(R.string.item_pr, UiFormat.volume(item.maxWeightKg), item.maxWeightReps));
            }
            binding.detailPrLabel.setText(R.string.detail_pr);
            binding.detailVolumeValue.setText(UiFormat.volume(item.totalVolume));
            binding.detailVolumeLabel.setText(R.string.detail_volume);
            binding.detailSetsValue.setText(String.valueOf(item.setCount));
            binding.detailSetsLabel.setText(R.string.detail_sets);
            binding.detailAvgValue.setText(item.avgWeightKg == null ? "-" : UiFormat.volume(item.avgWeightKg));
            binding.detailAvgLabel.setText(R.string.detail_avg);
            binding.detailLastTrained.setText(item.lastTrainedMs == null ? "" :
                    getString(R.string.detail_last_trained, UiFormat.date(item.lastTrainedMs)));
            return;
        }
    }

    private void confirmDeleteSet(WorkoutSetWithEquipmentName item) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.item_delete)
                .setMessage(getString(R.string.item_delete))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        viewModel.deleteSet(item.setId, () ->
                                Toast.makeText(this, R.string.equipment_deleted, Toast.LENGTH_SHORT).show()))
                .show();
    }

    private void openAddSetDialog() {
        DialogAddSetBinding b = DialogAddSetBinding.inflate(getLayoutInflater());
        b.equipmentName.setText(getString(R.string.add_set_for, binding.detailName.getText()));
        b.attachPhotoButton.setText(R.string.add_set_attachment);
        b.cancelButton.setText(R.string.cancel);
        b.saveButton.setText(R.string.add_set_save);
        pendingPhotoUri = null;
        pendingPhotoPreview = b.photoPreview;
        b.attachPhotoButton.setOnClickListener(v -> photoLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(b.getRoot()).create();
        b.cancelButton.setOnClickListener(v -> dialog.dismiss());
        b.saveButton.setOnClickListener(v -> {
            float weight = parseFloat(b.weightInput.getText() == null ? "" : b.weightInput.getText().toString());
            int reps = parseInt(b.repsInput.getText() == null ? "" : b.repsInput.getText().toString());
            if (weight <= 0 || reps <= 0) {
                Toast.makeText(this, R.string.add_set_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.addSet(equipmentId, weight, reps, pendingPhotoUri, (id, isPr) -> {
                pendingPhotoUri = null;
                pendingPhotoPreview = null;
                Toast.makeText(this, isPr ? R.string.item_pr_today : R.string.add_set_save, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        });
        dialog.show();

        viewModel.loadPrefill(equipmentId, (weightKg, reps) -> runOnUiThread(() -> {
            if (weightKg > 0) b.weightInput.setText(String.valueOf(weightKg));
            if (reps > 0) b.repsInput.setText(String.valueOf(reps));
        }));
    }

    private float parseFloat(String text) {
        try { return Float.parseFloat(text.trim().replace(',', '.')); } catch (Exception e) { return 0f; }
    }

    private int parseInt(String text) {
        try { return Integer.parseInt(text.trim()); } catch (Exception e) { return 0; }
    }
}
