package com.example.plantcatalog.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.plantcatalog.R;
import com.example.plantcatalog.databinding.ActivityPhotoViewerBinding;

import java.io.File;

public class PhotoViewerActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "extra_image_path";
    public static final String EXTRA_TITLE = "extra_title";

    private ActivityPhotoViewerBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPhotoViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String imagePath = getIntent().getStringExtra(EXTRA_IMAGE_PATH);
        String title = getIntent().getStringExtra(EXTRA_TITLE);

        if (title != null && !title.isEmpty()) {
            binding.tvPhotoTitle.setText(title);
        }

        if (imagePath == null || imagePath.isEmpty()) {
            Toast.makeText(this, R.string.error_image_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        File file = new File(imagePath);
        if (!file.exists()) {
            Toast.makeText(this, R.string.error_image_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Glide.with(this)
                .load(file)
                .placeholder(R.drawable.ic_plant_placeholder)
                .error(R.drawable.ic_plant_placeholder)
                .into(binding.zoomableImageView);

        binding.btnCloseViewer.setOnClickListener(v -> finish());
        binding.btnResetZoom.setOnClickListener(v -> binding.zoomableImageView.resetZoom());
    }
}
