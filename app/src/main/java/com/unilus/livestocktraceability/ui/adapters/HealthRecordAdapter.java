package com.unilus.livestocktraceability.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.HealthRecord;

import java.util.ArrayList;
import java.util.List;

public class HealthRecordAdapter extends RecyclerView.Adapter<HealthRecordAdapter.ViewHolder> {

    private List<HealthRecord> records = new ArrayList<>();

    public void setRecords(List<HealthRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_health_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(records.get(position));
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTypeIcon;
        private final TextView tvRecordType;
        private final TextView tvMedication;
        private final TextView tvVetName;
        private final TextView tvEventDate;
        private final TextView tvNextDue;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTypeIcon = itemView.findViewById(R.id.tvTypeIcon);
            tvRecordType = itemView.findViewById(R.id.tvRecordType);
            tvMedication = itemView.findViewById(R.id.tvMedication);
            tvVetName = itemView.findViewById(R.id.tvVetName);
            tvEventDate = itemView.findViewById(R.id.tvEventDate);
            tvNextDue = itemView.findViewById(R.id.tvNextDue);
        }

        void bind(HealthRecord record) {
            // Set icon based on record type
            String type = record.getRecordType();
            switch (type != null ? type.toLowerCase() : "") {
                case "vaccination":
                    tvTypeIcon.setText("💉");
                    tvRecordType.setText("Vaccination");
                    break;
                case "treatment":
                    tvTypeIcon.setText("💊");
                    tvRecordType.setText("Treatment");
                    break;
                case "checkup":
                    tvTypeIcon.setText("🩺");
                    tvRecordType.setText("Checkup");
                    break;
                default:
                    tvTypeIcon.setText("📋");
                    tvRecordType.setText(type != null ? type : "Record");
            }

            // Medication / treatment type
            String med = record.getMedication();
            String treatType = record.getTreatmentType();
            if (med != null && !med.trim().isEmpty()) {
                tvMedication.setText(med);
                tvMedication.setVisibility(View.VISIBLE);
            } else if (treatType != null && !treatType.trim().isEmpty()) {
                tvMedication.setText(treatType);
                tvMedication.setVisibility(View.VISIBLE);
            } else {
                tvMedication.setVisibility(View.GONE);
            }

            // Vet name
            String vet = record.getVeterinarianName();
            if (vet != null && !vet.trim().isEmpty()) {
                tvVetName.setText("Vet: " + vet);
                tvVetName.setVisibility(View.VISIBLE);
            } else {
                tvVetName.setVisibility(View.GONE);
            }

            // Date
            tvEventDate.setText(record.getEventDate());

            // Next due
            String nextDue = record.getNextDueDate();
            if (nextDue != null && !nextDue.trim().isEmpty()) {
                tvNextDue.setText("Next: " + nextDue);
                tvNextDue.setVisibility(View.VISIBLE);
            } else {
                tvNextDue.setVisibility(View.GONE);
            }
        }
    }
}
