package com.example.plantcatalog.ui;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.plantcatalog.R;
import com.example.plantcatalog.data.PlantDatabaseHelper;
import com.example.plantcatalog.databinding.ActivityAddEditPlantBinding;
import com.example.plantcatalog.model.Plant;
import com.example.plantcatalog.util.ImageStorageHelper;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddEditPlantActivity extends AppCompatActivity {

    public static final String EXTRA_PLANT_ID = "extra_plant_id";
    private static final String STATE_NEW_IMAGE_PATH = "state_new_image_path";
    private static final String STATE_CAMERA_URI = "state_camera_uri";

    private ActivityAddEditPlantBinding binding;
    private PlantDatabaseHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private long editPlantId = -1L;
    private Plant existingPlant;
    private String currentImagePath;
    private String originalImagePath;
    private Uri pendingCameraUri;
    private boolean savedSuccessfully = false;
    private boolean isProcessingImage = false;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    processImageInBackground(uri, false);
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                Uri capturedUri = pendingCameraUri;
                pendingCameraUri = null;
                if (success && capturedUri != null) {
                    processImageInBackground(capturedUri, true);
                } else {
                    ImageStorageHelper.cleanupTempCameraUri(this, capturedUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditPlantBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = PlantDatabaseHelper.getInstance(this);
        editPlantId = getIntent().getLongExtra(EXTRA_PLANT_ID, -1L);

        if (savedInstanceState != null) {
            currentImagePath = savedInstanceState.getString(STATE_NEW_IMAGE_PATH);
            String uriStr = savedInstanceState.getString(STATE_CAMERA_URI);
            if (uriStr != null) {
                pendingCameraUri = Uri.parse(uriStr);
            }
        }

        if (editPlantId > 0) {
            setTitle(R.string.title_edit_plant);
            loadExistingPlant();
        } else {
            setTitle(R.string.title_add_plant);
            binding.etWateringDays.setText("3");
            updatePhotoPreview();
        }

        binding.btnPickGallery.setOnClickListener(v -> pickMediaLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        ));

        binding.btnTakePhoto.setOnClickListener(v -> launchCamera());
        binding.btnSave.setOnClickListener(v -> savePlant());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentImagePath != null) {
            outState.putString(STATE_NEW_IMAGE_PATH, currentImagePath);
        }
        if (pendingCameraUri != null) {
            outState.putString(STATE_CAMERA_URI, pendingCameraUri.toString());
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!savedSuccessfully && currentImagePath != null
                && !currentImagePath.equals(originalImagePath)) {
            ImageStorageHelper.deleteImageFile(currentImagePath);
        }
        executor.shutdown();
    }

    private void loadExistingPlant() {
        executor.execute(() -> {
            Plant plant = dbHelper.getPlantById(editPlantId);
            mainHandler.post(() -> {
                if (plant == null) {
                    Toast.makeText(this, R.string.plant_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                existingPlant = plant;
                originalImagePath = plant.getImagePath();
                if (currentImagePath == null) {
                    currentImagePath = originalImagePath;
                }
                binding.etName.setText(plant.getName());
                binding.etSpecies.setText(plant.getSpecies());
                binding.etLight.setText(plant.getLight());
                binding.etWateringDays.setText(String.valueOf(plant.getWateringDays()));
                binding.etWateringNotes.setText(plant.getWateringNotes());
                binding.etTemperature.setText(plant.getTemperature());
                binding.etNotes.setText(plant.getNotes());
                updatePhotoPreview();
            });
        });
    }

    private void launchCamera() {
        try {
            pendingCameraUri = ImageStorageHelper.createTempCameraUri(this);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.error_camera_init, e.getMessage()),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void processImageInBackground(Uri sourceUri, boolean deleteTempSource) {
        setProcessingState(true);
        String previousUnsavedPath = (currentImagePath != null && !currentImagePath.equals(originalImagePath))
                ? currentImagePath
                : null;

        executor.execute(() -> {
            try {
                String compressedPath = ImageStorageHelper.saveCompressedImage(this, sourceUri);
                if (deleteTempSource) {
                    ImageStorageHelper.cleanupTempCameraUri(this, sourceUri);
                }
                if (previousUnsavedPath != null) {
                    ImageStorageHelper.deleteImageFile(previousUnsavedPath);
                }
                mainHandler.post(() -> {
                    currentImagePath = compressedPath;
                    setProcessingState(false);
                    updatePhotoPreview();
                });
            } catch (Exception e) {
                if (deleteTempSource) {
                    ImageStorageHelper.cleanupTempCameraUri(this, sourceUri);
                }
                mainHandler.post(() -> {
                    setProcessingState(false);
                    Toast.makeText(this,
                            getString(R.string.error_image_processing, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setProcessingState(boolean processing) {
        isProcessingImage = processing;
        binding.progressImage.setVisibility(processing ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!processing);
        binding.btnPickGallery.setEnabled(!processing);
        binding.btnTakePhoto.setEnabled(!processing);
    }

    private void updatePhotoPreview() {
        if (currentImagePath != null && !currentImagePath.isEmpty()) {
            Glide.with(this)
                    .load(new File(currentImagePath))
                    .centerCrop()
                    .placeholder(R.drawable.ic_plant_placeholder)
                    .into(binding.ivPhotoPreview);
            String sizeText = ImageStorageHelper.formatFileSize(currentImagePath);
            if (!sizeText.isEmpty()) {
                binding.tvImageSizeInfo.setText(getString(R.string.compressed_size_fmt, sizeText));
                binding.tvImageSizeInfo.setVisibility(View.VISIBLE);
            }
        } else {
            binding.ivPhotoPreview.setImageResource(R.drawable.ic_plant_placeholder);
            binding.tvImageSizeInfo.setVisibility(View.GONE);
        }
    }

    private void savePlant() {
        if (isProcessingImage) {
            return;
        }
        String name = getTextTrimmed(binding.etName);
        if (TextUtils.isEmpty(name)) {
            binding.tilName.setError(getString(R.string.error_name_required));
            binding.etName.requestFocus();
            return;
        }
        binding.tilName.setError(null);

        int wateringDays = 3;
        String daysStr = getTextTrimmed(binding.etWateringDays);
        if (!daysStr.isEmpty()) {
            try {
                wateringDays = Integer.parseInt(daysStr);
                if (wateringDays < 1 || wateringDays > 365) {
                    binding.tilWateringDays.setError(getString(R.string.error_watering_range));
                    return;
                }
            } catch (NumberFormatException e) {
                binding.tilWateringDays.setError(getString(R.string.error_watering_range));
                return;
            }
        }
        binding.tilWateringDays.setError(null);

        Plant plant = (existingPlant != null) ? existingPlant : new Plant();
        plant.setName(name);
        plant.setSpecies(getTextTrimmed(binding.etSpecies));
        plant.setLight(getTextTrimmed(binding.etLight));
        plant.setWateringDays(wateringDays);
        plant.setWateringNotes(getTextTrimmed(binding.etWateringNotes));
        plant.setTemperature(getTextTrimmed(binding.etTemperature));
        plant.setNotes(getTextTrimmed(binding.etNotes));
        plant.setImagePath(currentImagePath);

        binding.btnSave.setEnabled(false);
        executor.execute(() -> {
            if (editPlantId > 0 && existingPlant != null) {
                dbHelper.updatePlant(plant);
                if (originalImagePath != null && !originalImagePath.equals(currentImagePath)) {
                    ImageStorageHelper.deleteImageFile(originalImagePath);
                }
            } else {
                dbHelper.insertPlant(plant);
            }
            mainHandler.post(() -> {
                savedSuccessfully = true;
                Toast.makeText(this, R.string.plant_saved, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private String getTextTrimmed(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
