package com.example.pharma.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pharma.R;
import com.example.pharma.data.relation.MedicineWithSubstances;
import com.example.pharma.databinding.ItemMedicineBinding;
import com.example.pharma.domain.RiskReport;
import com.example.pharma.domain.Severity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.MedicineHolder> {
    public interface Listener {
        void onOpen(MedicineWithSubstances medicine);

        void onMenu(MedicineWithSubstances medicine, View anchor);
    }

    private final Listener listener;
    private List<MedicineWithSubstances> items = Collections.emptyList();
    private RiskReport report = RiskReport.empty();

    public MedicineAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<MedicineWithSubstances> items, RiskReport report) {
        this.items = items == null ? Collections.emptyList() : new ArrayList<>(items);
        this.report = report == null ? RiskReport.empty() : report;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MedicineHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMedicineBinding binding = ItemMedicineBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false);
        return new MedicineHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MedicineHolder holder, int position) {
        holder.bind(items.get(position), report);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class MedicineHolder extends RecyclerView.ViewHolder {
        private final ItemMedicineBinding binding;

        MedicineHolder(ItemMedicineBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(MedicineWithSubstances item, RiskReport riskReport) {
            Context context = binding.getRoot().getContext();
            int medicineId = item.medicine.id;
            Severity severity = riskReport.highestSeverityFor(medicineId);
            int conflictCount = riskReport.conflictCountFor(medicineId);

            binding.medicineName.setText(item.medicine.name);
            binding.medicineMeta.setText(context.getString(
                    R.string.medicine_meta,
                    item.medicine.form,
                    item.medicine.dosage));

            if (TextUtils.isEmpty(item.substanceNames())) {
                binding.medicineSubstances.setText(R.string.medicine_substances_empty);
            } else {
                binding.medicineSubstances.setText(item.substanceNames());
            }

            int color = SeverityUi.color(context, severity);
            binding.iconContainer.setBackground(SeverityUi.circleBackground(context, severity));
            binding.medicineIcon.setImageResource(SeverityUi.iconRes(severity));
            binding.medicineIcon.setImageTintList(ColorStateList.valueOf(color));

            binding.riskBadge.setText(conflictCount > 0
                    ? context.getString(
                            R.string.badge_risk,
                            SeverityUi.label(context, severity),
                            conflictCount)
                    : context.getString(R.string.badge_no_conflicts));
            binding.riskBadge.setTextColor(color);
            binding.riskBadge.setBackground(SeverityUi.badgeBackground(context, severity));

            binding.getRoot().setOnClickListener(view -> listener.onOpen(item));
            binding.moreButton.setOnClickListener(view -> listener.onMenu(item, view));
        }
    }
}
