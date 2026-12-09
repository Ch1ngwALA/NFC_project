package com.unilus.livestocktraceability.ui.registration;

import android.app.PendingIntent;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.IntentCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.data.model.NFCTagData;
import com.unilus.livestocktraceability.ui.common.PhotoCaptureHelper;
import com.unilus.livestocktraceability.ui.viewmodel.AnimalViewModel;
import com.unilus.livestocktraceability.utils.PhotoUtils;
import com.unilus.livestocktraceability.utils.ValidationUtils;
import com.unilus.livestocktraceability.utils.auth.AccountManager;
import com.unilus.livestocktraceability.utils.nfc.NFCManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Registers an animal and (optionally) writes its identity to an NFC tag in one
 * flow: Save → hold tag → tag UID is linked to the animal record.
 */
public class AnimalRegistrationActivity extends AppCompatActivity {
    private static final String[] SPECIES = { "Cattle", "Goat", "Sheep", "Pig", "Chicken", "Other" };

    private TextInputEditText etAnimalId, etName, etBreed, etColor, etOwnerName, etOwnerContact;
    private AutoCompleteTextView etSpecies;
    private TextInputLayout tilSpecies, tilOwnerContact;
    private ChipGroup chipGender;
    private MaterialButton btnSave, btnWriteNfc;
    private View writeCard;
    private TextView tvWriteTitle, tvWriteStatus;

    private AnimalViewModel animalViewModel;
    private NFCManager nfcManager;
    private NfcAdapter nfcAdapter;
    private PendingIntent pendingIntent;
    private final ExecutorService nfcIo = Executors.newSingleThreadExecutor();

    private boolean writeMode = false;
    private boolean writing = false;
    private boolean destroyed = false;
    private Animal savedAnimal;
    private String scannedTagUid;
    private String photoPath;
    private android.widget.ImageView ivPhoto;
    private View ivPhotoPlaceholder;
    private TextView tvPhotoHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_animal_registration);

        Toolbar toolbar = findViewById(R.id.toolbarReg);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Register animal");
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (writeMode) {
                    exitWriteMode();
                } else {
                    finish();
                }
            }
        });

        bindViews();
        animalViewModel = new ViewModelProvider(this).get(AnimalViewModel.class);
        nfcManager = new NFCManager(this);
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        etSpecies.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, SPECIES));

        Intent in = getIntent();
        String presetId = in.getStringExtra("animalId");
        etAnimalId.setText(presetId != null && !presetId.trim().isEmpty() ? presetId : UUID.randomUUID().toString());
        scannedTagUid = in.getStringExtra("nfcTagUid");

        String ownerName = in.getStringExtra("nfcOwnerName");
        if (ownerName == null || ownerName.trim().isEmpty()) {
            ownerName = AccountManager.displayName();
        }
        if (ownerName != null) {
            etOwnerName.setText(ownerName.trim());
        }
        String ownerContact = in.getStringExtra("nfcOwnerContact");
        if (ownerContact == null || ownerContact.trim().isEmpty()) {
            ownerContact = AccountManager.getPhone(this);
        }
        if (ownerContact != null) {
            etOwnerContact.setText(ownerContact.trim());
        }

        ivPhoto = findViewById(R.id.ivPhoto);
        ivPhoto.setClipToOutline(true);
        ivPhotoPlaceholder = findViewById(R.id.ivPhotoPlaceholder);
        tvPhotoHint = findViewById(R.id.tvPhotoHint);
        PhotoCaptureHelper photos = new PhotoCaptureHelper(this, () -> text(etAnimalId), path -> {
            photoPath = path;
            android.graphics.Bitmap bmp = PhotoUtils.loadThumb(path, 256);
            ivPhoto.setImageBitmap(bmp);
            ivPhoto.setVisibility(bmp != null ? View.VISIBLE : View.GONE);
            ivPhotoPlaceholder.setVisibility(bmp != null ? View.GONE : View.VISIBLE);
            tvPhotoHint.setText("Change photo");
        });
        findViewById(R.id.photoFrame).setOnClickListener(v -> photos.show());

        btnSave.setOnClickListener(v -> save(false));
        btnWriteNfc.setOnClickListener(v -> save(true));
        findViewById(R.id.btnCancelWrite).setOnClickListener(v -> exitWriteMode());

        if (nfcAdapter != null) {
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                flags |= PendingIntent.FLAG_MUTABLE;
            }
            pendingIntent = PendingIntent.getActivity(this, 0,
                    new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), flags);
        } else {
            btnWriteNfc.setEnabled(false);
            btnWriteNfc.setText("No NFC on this device");
        }
    }

    private void bindViews() {
        etAnimalId = findViewById(R.id.etAnimalId);
        etName = findViewById(R.id.etName);
        etSpecies = findViewById(R.id.etSpecies);
        tilSpecies = findViewById(R.id.tilSpecies);
        etBreed = findViewById(R.id.etBreed);
        etColor = findViewById(R.id.etColor);
        etOwnerName = findViewById(R.id.etOwnerName);
        etOwnerContact = findViewById(R.id.etOwnerContact);
        tilOwnerContact = findViewById(R.id.tilOwnerContact);
        chipGender = findViewById(R.id.chipGender);
        btnSave = findViewById(R.id.btnSave);
        btnWriteNfc = findViewById(R.id.btnWriteNfc);
        writeCard = findViewById(R.id.writeCard);
        tvWriteTitle = findViewById(R.id.tvWriteTitle);
        tvWriteStatus = findViewById(R.id.tvWriteStatus);
    }

    // ── Save ──

    private void save(boolean thenWriteTag) {
        tilSpecies.setError(null);
        tilOwnerContact.setError(null);

        String species = etSpecies.getText().toString().trim();
        if (species.isEmpty()) {
            tilSpecies.setError("Choose a species");
            return;
        }
        String contact = text(etOwnerContact).replaceAll("[\\s-]", "");
        if (!contact.isEmpty() && !ValidationUtils.isValidPhoneNumber(contact)) {
            tilOwnerContact.setError("Use a Zambian number like 0977123456 or +260977123456");
            return;
        }
        if (thenWriteTag && nfcAdapter != null && !nfcAdapter.isEnabled()) {
            showEnableNfcDialog();
            return;
        }

        String gender = chipGender.getCheckedChipId() == R.id.chipMale ? "male"
                : chipGender.getCheckedChipId() == R.id.chipFemale ? "female" : null;

        Animal animal = new Animal(text(etAnimalId), new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        animal.setLocalName(ValidationUtils.sanitizeInput(text(etName)));
        animal.setSpecies(species.toLowerCase(Locale.ROOT));
        animal.setBreed(ValidationUtils.sanitizeInput(text(etBreed)));
        animal.setGender(gender);
        animal.setColor(ValidationUtils.sanitizeInput(text(etColor)));
        animal.setOwnerName(ValidationUtils.sanitizeInput(text(etOwnerName)));
        animal.setOwnerContact(contact);
        // Signed-in users own the record from the start; otherwise it's claimed at first sync.
        animal.setOwnerId(AccountManager.uid());
        animal.setPhotoPath(photoPath);
        if (scannedTagUid != null) {
            animal.setNfcTagId(scannedTagUid);
        }

        btnSave.setEnabled(false);
        btnWriteNfc.setEnabled(false);
        animalViewModel.insert(animal, () -> {
            if (destroyed) {
                return;
            }
            savedAnimal = animal;
            if (thenWriteTag) {
                enterWriteMode();
            } else {
                Toast.makeText(this, "Animal saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    // ── NFC write ──

    private void enterWriteMode() {
        writeMode = true;
        writeCard.setVisibility(View.VISIBLE);
        tvWriteTitle.setText("Ready to write");
        tvWriteStatus.setText("Hold a tag against the back of your phone");
        btnSave.setEnabled(false);
        btnWriteNfc.setEnabled(false);
        if (nfcAdapter != null) {
            nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
        }
    }

    private void exitWriteMode() {
        writeMode = false;
        writing = false;
        writeCard.setVisibility(View.GONE);
        if (savedAnimal != null) {
            // Already saved — nothing more to edit here.
            Toast.makeText(this, "Animal saved. Its tag hasn't been written yet.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfcAdapter != null && writeMode) {
            nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        nfcIo.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!writeMode || writing || savedAnimal == null) {
            return;
        }
        String action = intent.getAction();
        if (NfcAdapter.ACTION_TAG_DISCOVERED.equals(action) || NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {
            Tag tag = IntentCompat.getParcelableExtra(intent, NfcAdapter.EXTRA_TAG, Tag.class);
            if (tag != null) {
                writeTag(tag);
            }
        }
    }

    private void writeTag(Tag tag) {
        writing = true;
        tvWriteTitle.setText("Writing…");
        tvWriteStatus.setText("Keep the tag in place");

        final String uid = NFCManager.tagUid(tag);
        final Animal animal = savedAnimal;

        // Never overwrite a tag that already identifies a different animal.
        animalViewModel.lookup(null, uid, existing -> {
            if (destroyed) {
                return;
            }
            if (existing != null && !existing.getAnimalId().equals(animal.getAnimalId())) {
                writeFailed("This tag already belongs to " + (existing.getLocalName() != null
                        && !existing.getLocalName().isEmpty() ? existing.getLocalName() : "another animal")
                        + ". Use a different tag.");
                return;
            }
            NFCTagData data = new NFCTagData();
            data.setAnimalId(animal.getAnimalId());
            data.setRegistrationDate(new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date()));
            data.setOwnerName(animal.getOwnerName());
            data.setOwnerContact(animal.getOwnerContact());

            nfcIo.execute(() -> {
                String error = null;
                try {
                    nfcManager.writeToTag(tag, data);
                } catch (Exception e) {
                    error = e.getMessage() != null ? e.getMessage() : "Couldn't write to the tag";
                }
                final String err = error;
                runOnUiThread(() -> {
                    if (destroyed) {
                        return;
                    }
                    if (err != null) {
                        writeFailed(err + ". Hold the tag steady and try again.");
                    } else {
                        animalViewModel.linkNfcTag(animal.getAnimalId(), uid, ok -> {
                            Toast.makeText(this, "Tag written and linked", Toast.LENGTH_LONG).show();
                            finish();
                        });
                    }
                });
            });
        });
    }

    private void writeFailed(String message) {
        writing = false;
        tvWriteTitle.setText("Couldn't write tag");
        tvWriteStatus.setText(message);
    }

    private void showEnableNfcDialog() {
        new AlertDialog.Builder(this)
                .setTitle("NFC is turned off")
                .setMessage("Turn on NFC in your phone settings to write a tag.")
                .setPositiveButton("Open settings", (d, w) -> startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)))
                .setNegativeButton("Not now", null)
                .show();
    }

    private static String text(TextInputEditText f) {
        return f.getText() != null ? f.getText().toString().trim() : "";
    }
}
