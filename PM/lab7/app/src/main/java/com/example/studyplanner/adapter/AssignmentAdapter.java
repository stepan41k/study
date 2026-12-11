package com.example.studyplanner.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studyplanner.R;
import com.example.studyplanner.model.Assignment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.Holder> {
    public interface OnCalendarClick { void onClick(Assignment item); }

    private List<Assignment> list = new ArrayList<>();
    private final OnCalendarClick calendarListener;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    public AssignmentAdapter(OnCalendarClick calendarListener) {
        this.calendarListener = calendarListener;
    }

    public void setItems(List<Assignment> items) {
        this.list = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Assignment a = list.get(position);
        holder.tvTitle.setText(String.format("%s: %s", a.getSubject(), a.getTitle()));
        holder.tvDeadline.setText("Срок: " + sdf.format(new Date(a.getDeadlineTimestamp())));
        holder.btnCalendar.setOnClickListener(v -> calendarListener.onClick(a));
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDeadline;
        Button btnCalendar;
        Holder(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvSubjectTitle);
            tvDeadline = v.findViewById(R.id.tvDeadline);
            btnCalendar = v.findViewById(R.id.btnExportCalendar);
        }
    }
}