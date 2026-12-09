package com.unilus.livestocktraceability.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.utils.PhotoUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AnimalAdapter extends RecyclerView.Adapter<AnimalAdapter.AnimalViewHolder> {

    private List<Animal> all = new ArrayList<>();
    private List<Animal> shown = new ArrayList<>();
    private String query = "";
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Animal animal);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setAnimals(List<Animal> animals) {
        this.all = animals != null ? animals : new ArrayList<>();
        applyFilter();
    }

    /** Case-insensitive match on name, species, breed, owner, colour, and animal / tag ID. */
    public void filter(String query) {
        this.query = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        applyFilter();
    }

    private void applyFilter() {
        if (query.isEmpty()) {
            shown = new ArrayList<>(all);
        } else {
            List<Animal> out = new ArrayList<>();
            for (Animal a : all) {
                if (matches(a.getLocalName()) || matches(a.getSpecies()) || matches(a.getBreed())
                        || matches(a.getOwnerName()) || matches(a.getColor())
                        || matches(a.getAnimalId()) || matches(a.getNfcTagId())) {
                    out.add(a);
                }
            }
            shown = out;
        }
        notifyDataSetChanged();
    }

    private boolean matches(String field) {
        return field != null && field.toLowerCase(Locale.getDefault()).contains(query);
    }

    @NonNull
    @Override
    public AnimalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_animal, parent, false);
        return new AnimalViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AnimalViewHolder holder, int position) {
        holder.bind(shown.get(position));
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    class AnimalViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName, tvId, tvSpecies, tvSyncStatus, tvAvatar;
        private final android.widget.ImageView ivAvatar;

        AnimalViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvAnimalName);
            tvId = itemView.findViewById(R.id.tvAnimalId);
            tvSpecies = itemView.findViewById(R.id.tvSpecies);
            tvSyncStatus = itemView.findViewById(R.id.tvSyncStatus);
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            ivAvatar.setClipToOutline(true);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onItemClick(shown.get(position));
                }
            });
        }

        void bind(Animal animal) {
            String name = notBlank(animal.getLocalName()) ? animal.getLocalName() : "Unnamed";
            tvName.setText(name);

            StringBuilder sub = new StringBuilder(notBlank(animal.getSpecies()) ? capitalize(animal.getSpecies()) : "Unknown");
            if (notBlank(animal.getBreed())) {
                sub.append(" · ").append(animal.getBreed());
            }
            tvSpecies.setText(sub);

            String owner = notBlank(animal.getOwnerName()) ? "Owner: " + animal.getOwnerName() + " · " : "";
            tvId.setText(owner + "#" + shortId(animal.getAnimalId()));

            if (animal.isSynced()) {
                tvSyncStatus.setText("Synced");
                tvSyncStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.colorSynced));
                tvSyncStatus.setBackgroundResource(R.drawable.pill_synced);
            } else {
                tvSyncStatus.setText("Pending");
                tvSyncStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.colorUnsynced));
                tvSyncStatus.setBackgroundResource(R.drawable.pill_pending);
            }
            tvAvatar.setText(name.substring(0, 1).toUpperCase(Locale.getDefault()));
            android.graphics.Bitmap thumb = PhotoUtils.loadThumb(animal.getPhotoPath(), 96);
            ivAvatar.setVisibility(thumb != null ? View.VISIBLE : View.GONE);
            if (thumb != null) {
                ivAvatar.setImageBitmap(thumb);
            }
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String capitalize(String s) {
        return s.substring(0, 1).toUpperCase(Locale.getDefault()) + s.substring(1);
    }

    private static String shortId(String id) {
        return id != null && id.length() > 8 ? id.substring(0, 8) : id;
    }
}
