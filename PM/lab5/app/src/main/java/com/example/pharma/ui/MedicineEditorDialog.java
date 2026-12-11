package com.example.pharma.ui;

import android.app.Activity;
import android.content.DialogInterface;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.pharma.R;
import com.example.pharma.data.entity.Medicine;
import com.example.pharma.data.entity.Substance;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.databinding.DialogMedicineBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Create/edit form shared by the list and the detail screen. */
public final class MedicineEditorDialog {
    public interface OnSaveListener {
        void onSave(Medicine medicine, List<Integer> substanceIds);
    }

    private MedicineEditorDialog() {
    }

    public static void show(Activity activity,
                            @Nullable MedicineWithSubstances existing,
                            List<Substance> substances,
                            OnSaveListener listener) {
        DialogMedicineBinding binding = DialogMedicineBinding.inflate(
                activity.getLayoutInflater());
        boolean editing = existing != null;

        if (editing) {
            binding.nameInput.setText(existing.medicine.name);
            binding.formInput.setText(existing.medicine.form);
            binding.dosageInput.setText(existing.medicine.dosage);
        } else {
            binding.formInput.setText(R.string.medicine_form_default);
            binding.dosageInput.setText(R.string.medicine_dosage_default);
        }

        List<Integer> selected = new ArrayList<>();
        if (editing) {
            selected.addAll(existing.substanceIds());
        }
        for (Substance substance : substances) {
            Chip chip = new Chip(activity);
            chip.setId(View.generateViewId());
            chip.setTag(substance.id);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setChipMinHeight(UiUtils.dp(activity, 40));
            chip.setEnsureMinTouchTargetSize(true);
            chip.setText(substance.name);
            chip.setChecked(selected.contains(substance.id));
            binding.substanceChips.addView(chip);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(editing ? R.string.edit_medicine : R.string.add_medicine)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(unused -> {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)
                    .setOnClickListener(view -> {
                        String name = text(binding.nameInput.getText());
                        if (TextUtils.isEmpty(name)) {
                            binding.nameLayout.setError(
                                    activity.getString(R.string.medicine_name_required));
                            return;
                        }
                        binding.nameLayout.setError(null);

                        List<Integer> ids = selectedSubstanceIds(binding);
                        if (ids.isEmpty()) {
                            new MaterialAlertDialogBuilder(activity)
                                    .setMessage(R.string.medicine_substances_required)
                                    .setPositiveButton(android.R.string.ok, null)
                                    .show();
                            return;
                        }

                        String form = text(binding.formInput.getText());
                        String dosage = text(binding.dosageInput.getText());
                        if (TextUtils.isEmpty(form)) {
                            form = activity.getString(R.string.medicine_form_default);
                        }
                        if (TextUtils.isEmpty(dosage)) {
                            dosage = activity.getString(R.string.medicine_dosage_default);
                        }

                        Medicine medicine = new Medicine(name, form, dosage);
                        if (editing) {
                            medicine.id = existing.medicine.id;
                            medicine.createdAt = existing.medicine.createdAt;
                        }
                        listener.onSave(medicine, ids);
                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    private static List<Integer> selectedSubstanceIds(DialogMedicineBinding binding) {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < binding.substanceChips.getChildCount(); i++) {
            View child = binding.substanceChips.getChildAt(i);
            if (child instanceof Chip && ((Chip) child).isChecked()) {
                Object tag = child.getTag();
                if (tag instanceof Integer) {
                    ids.add((Integer) tag);
                }
            }
        }
        return ids;
    }

    private static String text(CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }
}
