package com.unilus.livestocktraceability.ui.detail;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.ui.common.PhotoCaptureHelper;
import com.unilus.livestocktraceability.utils.PhotoUtils;
import com.unilus.livestocktraceability.ui.health.HealthRecordActivity;
import com.unilus.livestocktraceability.ui.movement.MovementRecordActivity;
import com.unilus.livestocktraceability.ui.registration.AnimalRegistrationActivity;
import com.unilus.livestocktraceability.ui.viewmodel.AnimalViewModel;
import com.unilus.livestocktraceability.ui.viewmodel.HealthRecordViewModel;
import com.unilus.livestocktraceability.ui.viewmodel.MovementViewModel;

import java.util.Locale;

public class AnimalDetailActivity extends AppCompatActivity {
    private TextView tvAvatar, tvName, tvId, tvSyncStatus;
    private TextView tvSpecies, tvBreed, tvGender, tvColor, tvLocation, tvRegDate, tvTag;
    private TextView tvOwner, tvOwnerContact;
    private MaterialButton btnHealth, btnMovement;
    private View detailContent, notFoundLayout;
    private TextView tvNotFoundMsg;
    private String animalId;
    private boolean fromNfcScan;
    private Animal currentAnimal;
    private AnimalViewModel animalViewModel;
    private android.widget.ImageView ivPhoto;
    private TextView tvPhotoHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_animal_detail);

        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Animal details");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        initViews();

        animalId = getIntent().getStringExtra("animalId");
        fromNfcScan = getIntent().getBooleanExtra("fromNfcScan", false);
        if (animalId == null || animalId.trim().isEmpty()) {
            Toast.makeText(this, "No animal selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        animalViewModel = new ViewModelProvider(this).get(AnimalViewModel.class);
        PhotoCaptureHelper photos = new PhotoCaptureHelper(this, () -> animalId, path -> {
            if (currentAnimal != null) {
                currentAnimal.setPhotoPath(path);
                animalViewModel.update(currentAnimal);
            }
        });
        findViewById(R.id.photoFrame).setOnClickListener(v -> photos.show());
        animalViewModel.getAnimalById(animalId).observe(this, animal -> {
            if (animal == null) {
                if (fromNfcScan) {
                    showNotFoundState();
                } else {
                    finish();
                }
                return;
            }
            currentAnimal = animal;
            detailContent.setVisibility(View.VISIBLE);
            notFoundLayout.setVisibility(View.GONE);

            String name = notBlank(animal.getLocalName()) ? animal.getLocalName() : "Unnamed animal";
            tvName.setText(name);
            tvAvatar.setText(name.substring(0, 1).toUpperCase(Locale.getDefault()));
            android.graphics.Bitmap photo = PhotoUtils.loadThumb(animal.getPhotoPath(), 256);
            ivPhoto.setVisibility(photo != null ? View.VISIBLE : View.GONE);
            tvAvatar.setVisibility(photo != null ? View.GONE : View.VISIBLE);
            if (photo != null) {
                ivPhoto.setImageBitmap(photo);
            }
            tvPhotoHint.setText(photo != null ? "Tap to change photo" : "Tap to add a photo");
            tvId.setText(animal.getAnimalId());
            tvSpecies.setText(orDash(animal.getSpecies()));
            tvBreed.setText(orDash(animal.getBreed()));
            tvGender.setText(orDash(animal.getGender()));
            tvColor.setText(orDash(animal.getColor()));
            tvLocation.setText(orDash(animal.getCurrentLocation()));
            tvRegDate.setText(orDash(animal.getRegistrationDate()));
            tvTag.setText(notBlank(animal.getNfcTagId()) ? animal.getNfcTagId() : "Not written yet");
            tvOwner.setText(orDash(animal.getOwnerName()));
            tvOwnerContact.setText(orDash(animal.getOwnerContact()));
            tvSyncStatus.setText(animal.isSynced() ? "✓  Synced to cloud" : "⏳  Waiting to sync");
        });

        new ViewModelProvider(this).get(HealthRecordViewModel.class).countForAnimal(animalId)
                .observe(this, n -> btnHealth.setText("Health" + countSuffix(n)));
        new ViewModelProvider(this).get(MovementViewModel.class).countForAnimal(animalId)
                .observe(this, n -> btnMovement.setText("Movements" + countSuffix(n)));

        btnHealth.setOnClickListener(v -> {
            Intent i = new Intent(this, HealthRecordActivity.class);
            i.putExtra("animalId", animalId);
            startActivity(i);
        });
        btnMovement.setOnClickListener(v -> {
            Intent i = new Intent(this, MovementRecordActivity.class);
            i.putExtra("animalId", animalId);
            startActivity(i);
        });

        findViewById(R.id.btnRegisterAnimal).setOnClickListener(v -> {
            Intent i = new Intent(this, AnimalRegistrationActivity.class);
            i.putExtra("animalId", animalId);
            i.putExtra("nfcTagUid", getIntent().getStringExtra("nfcTagUid"));
            i.putExtra("nfcOwnerName", getIntent().getStringExtra("nfcOwnerName"));
            i.putExtra("nfcOwnerContact", getIntent().getStringExtra("nfcOwnerContact"));
            startActivity(i);
            finish();
        });
    }

    private void showNotFoundState() {
        detailContent.setVisibility(View.GONE);
        notFoundLayout.setVisibility(View.VISIBLE);

        String ownerName = getIntent().getStringExtra("nfcOwnerName");
        String regDate = getIntent().getStringExtra("nfcRegDate");
        StringBuilder msg = new StringBuilder("Tag ID\n").append(animalId);
        if (notBlank(ownerName)) {
            msg.append("\n\nOwner: ").append(ownerName.trim());
        }
        if (notBlank(regDate)) {
            msg.append("\nRegistered: ").append(regDate.trim());
        }
        msg.append("\n\nThis animal isn't in this phone's records yet. Register it to start tracking its health and movements.");
        tvNotFoundMsg.setText(msg);
    }

    private void initViews() {
        tvAvatar = findViewById(R.id.tvDetailAvatar);
        ivPhoto = findViewById(R.id.ivDetailPhoto);
        tvPhotoHint = findViewById(R.id.tvDetailPhotoHint);
        ivPhoto.setClipToOutline(true);
        tvName = findViewById(R.id.tvDetailName);
        tvId = findViewById(R.id.tvDetailId);
        tvSyncStatus = findViewById(R.id.tvDetailSync);
        tvSpecies = findViewById(R.id.tvDetailSpecies);
        tvBreed = findViewById(R.id.tvDetailBreed);
        tvGender = findViewById(R.id.tvDetailGender);
        tvColor = findViewById(R.id.tvDetailColor);
        tvLocation = findViewById(R.id.tvDetailLocation);
        tvRegDate = findViewById(R.id.tvDetailRegDate);
        tvTag = findViewById(R.id.tvDetailTag);
        tvOwner = findViewById(R.id.tvDetailOwner);
        tvOwnerContact = findViewById(R.id.tvDetailOwnerContact);
        btnHealth = findViewById(R.id.btnAddHealth);
        btnMovement = findViewById(R.id.btnAddMovement);
        detailContent = findViewById(R.id.detailContent);
        notFoundLayout = findViewById(R.id.notFoundLayout);
        tvNotFoundMsg = findViewById(R.id.tvNotFoundMsg);
    }

    private static String countSuffix(Integer n) {
        return n != null && n > 0 ? " (" + n + ")" : "";
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String orDash(String s) {
        return notBlank(s) ? s : "—";
    }
}
