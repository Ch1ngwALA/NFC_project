package com.unilus.livestocktraceability.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;

import java.util.ArrayList;
import java.util.List;

public class MovementRecordAdapter extends RecyclerView.Adapter<MovementRecordAdapter.ViewHolder> {

    private List<MovementRecord> records = new ArrayList<>();

    public void setRecords(List<MovementRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movement_record, parent, false);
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
        private final TextView tvMoveIcon;
        private final TextView tvMoveType;
        private final TextView tvMoveLocations;
        private final TextView tvMoveOwner;
        private final TextView tvMoveDate;
        private final TextView tvMovePrice;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMoveIcon = itemView.findViewById(R.id.tvMoveIcon);
            tvMoveType = itemView.findViewById(R.id.tvMoveType);
            tvMoveLocations = itemView.findViewById(R.id.tvMoveLocations);
            tvMoveOwner = itemView.findViewById(R.id.tvMoveOwner);
            tvMoveDate = itemView.findViewById(R.id.tvMoveDate);
            tvMovePrice = itemView.findViewById(R.id.tvMovePrice);
        }

        void bind(MovementRecord record) {
            String type = record.getMovementType();
            switch (type != null ? type.toLowerCase() : "") {
                case "transfer":
                    tvMoveIcon.setText("🔄");
                    tvMoveType.setText("Transfer");
                    break;
                case "sale":
                    tvMoveIcon.setText("💰");
                    tvMoveType.setText("Sale");
                    break;
                case "slaughter":
                    tvMoveIcon.setText("🔪");
                    tvMoveType.setText("Slaughter");
                    break;
                case "death":
                    tvMoveIcon.setText("✝️");
                    tvMoveType.setText("Death");
                    break;
                default:
                    tvMoveIcon.setText("📦");
                    tvMoveType.setText(type != null ? type : "Movement");
            }

            // Locations
            String from = record.getFromLocation();
            String to = record.getToLocation();
            if (from != null && !from.isEmpty() && to != null && !to.isEmpty()) {
                tvMoveLocations.setText(from + " → " + to);
                tvMoveLocations.setVisibility(View.VISIBLE);
            } else if (to != null && !to.isEmpty()) {
                tvMoveLocations.setText("To: " + to);
                tvMoveLocations.setVisibility(View.VISIBLE);
            } else {
                tvMoveLocations.setVisibility(View.GONE);
            }

            // Owner
            String toOwner = record.getToOwnerName();
            if (toOwner != null && !toOwner.trim().isEmpty()) {
                tvMoveOwner.setText("To: " + toOwner);
                tvMoveOwner.setVisibility(View.VISIBLE);
            } else {
                tvMoveOwner.setVisibility(View.GONE);
            }

            // Date
            tvMoveDate.setText(record.getMovementDate());

            // Price
            double price = record.getSalePrice();
            if (price > 0) {
                tvMovePrice.setText(String.format("K %.0f", price));
                tvMovePrice.setVisibility(View.VISIBLE);
            } else {
                tvMovePrice.setVisibility(View.GONE);
            }
        }
    }
}
