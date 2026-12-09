package com.unilus.livestocktraceability.ui.scan;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.PendingIntent;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.IntentCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.model.NFCTagData;
import com.unilus.livestocktraceability.ui.detail.AnimalDetailActivity;
import com.unilus.livestocktraceability.ui.registration.AnimalRegistrationActivity;
import com.unilus.livestocktraceability.ui.viewmodel.AnimalViewModel;
import com.unilus.livestocktraceability.utils.nfc.NFCManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reads a tag and takes the user to the matching animal. A tag is matched by the
 * animal ID stored on it, falling back to the tag's hardware UID.
 */
public class NFCScanActivity extends AppCompatActivity {
    private NfcAdapter nfcAdapter;
    private NFCManager nfcManager;
    private PendingIntent pendingIntent;
    private AnimalViewModel animalViewModel;
    private final ExecutorService nfcIo = Executors.newSingleThreadExecutor();

    private TextView tvInstruction, tvStatus;
    private ProgressBar progressScan;
    private MaterialButton btnRetry, btnRegisterNew;
    private View pulseRing;
    private Animator pulse;
    private boolean handling = false;
    private boolean destroyed = false;
    /** Held while the "enable NFC" dialog is showing, to avoid stacking dialogs on resume. */
    private AlertDialog nfcDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nfc_scan);

        Toolbar toolbar = findViewById(R.id.toolbarScan);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Scan NFC tag");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvInstruction = findViewById(R.id.tvInstruction);
        tvStatus = findViewById(R.id.tvStatus);
        progressScan = findViewById(R.id.progressScan);
        btnRetry = findViewById(R.id.btnRetry);
        btnRegisterNew = findViewById(R.id.btnRegisterNew);
        pulseRing = findViewById(R.id.pulseRing);

        animalViewModel = new ViewModelProvider(this).get(AnimalViewModel.class);
        nfcManager = new NFCManager(this);
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        btnRetry.setOnClickListener(v -> showScanningState());

        if (!nfcManager.isNFCSupported()) {
            showError("NFC not supported", "This device doesn't have NFC hardware.");
            btnRetry.setVisibility(View.GONE);
            return;
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags |= PendingIntent.FLAG_MUTABLE;
        }
        pendingIntent = PendingIntent.getActivity(this, 0,
                new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), flags);

        showScanningState();

        // Opened by tapping a tag from outside the app (system dispatch / MainActivity forward)
        if (savedInstanceState == null) {
            handleIntent(getIntent());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfcAdapter == null) {
            return;
        }
        if (!nfcAdapter.isEnabled()) {
            showEnableNfcDialog();
        }
        nfcAdapter.enableForegroundDispatch(this, pendingIntent, null, null);
        startPulse();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
        stopPulse();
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
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {
            Tag tag = IntentCompat.getParcelableExtra(intent, NfcAdapter.EXTRA_TAG, Tag.class);
            if (tag != null) {
                handleTag(tag);
            }
        }
    }

    private void handleTag(Tag tag) {
        if (handling) {
            return;
        }
        handling = true;
        tvInstruction.setText("Reading tag…");
        tvStatus.setText("Keep the tag in place");
        btnRetry.setVisibility(View.GONE);
        btnRegisterNew.setVisibility(View.GONE);

        final String uid = NFCManager.tagUid(tag);
        nfcIo.execute(() -> {
            NFCTagData data = null;
            try {
                data = nfcManager.readFromTag(tag);
            } catch (Exception ignored) {
                // Blank / unreadable payload: we can still match on the tag's hardware UID below.
            }
            final NFCTagData tagData = data;
            runOnUiThread(() -> {
                if (!destroyed) {
                    resolve(uid, tagData);
                }
            });
        });
    }

    private void resolve(String uid, NFCTagData data) {
        String animalId = data != null && data.getAnimalId() != null && !data.getAnimalId().isEmpty()
                ? data.getAnimalId() : null;

        animalViewModel.lookup(animalId, uid, animal -> {
            if (destroyed) {
                return;
            }
            if (animal != null) {
                showSuccess(animal.getLocalName() != null && !animal.getLocalName().isEmpty()
                        ? animal.getLocalName() : "Animal found");
                open(animal.getAnimalId(), data, uid, false);
            } else if (animalId != null) {
                // Tag carries an ID this phone has never seen (e.g. registered on another device)
                showSuccess("Tag read");
                open(animalId, data, uid, true);
            } else {
                showBlankTag(uid);
            }
        });
    }

    private void open(String animalId, NFCTagData data, String uid, boolean unknownLocally) {
        pulseRing.postDelayed(() -> {
            if (destroyed) {
                return;
            }
            Intent intent = new Intent(this, AnimalDetailActivity.class);
            intent.putExtra("animalId", animalId);
            intent.putExtra("fromNfcScan", true);
            intent.putExtra("nfcTagUid", uid);
            if (unknownLocally && data != null) {
                intent.putExtra("nfcOwnerName", data.getOwnerName());
                intent.putExtra("nfcOwnerContact", data.getOwnerContact());
                intent.putExtra("nfcRegDate", data.getRegistrationDate());
            }
            startActivity(intent);
            finish();
        }, 450);
    }

    // ── States ──

    private void showScanningState() {
        handling = false;
        tvInstruction.setText("Hold the tag against the back of your phone");
        tvStatus.setText("Waiting for NFC tag…");
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        progressScan.setVisibility(View.VISIBLE);
        btnRetry.setVisibility(View.GONE);
        btnRegisterNew.setVisibility(View.GONE);
    }

    private void showSuccess(String message) {
        tvInstruction.setText(message);
        tvStatus.setText("Opening record…");
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.colorSynced));
        progressScan.setVisibility(View.GONE);
    }

    private void showBlankTag(String uid) {
        tvInstruction.setText("This tag isn't registered");
        tvStatus.setText("It's blank, or linked to an animal that isn't on this phone.");
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        progressScan.setVisibility(View.GONE);
        btnRetry.setVisibility(View.VISIBLE);
        btnRegisterNew.setVisibility(View.VISIBLE);
        btnRegisterNew.setOnClickListener(v -> {
            Intent intent = new Intent(this, AnimalRegistrationActivity.class);
            intent.putExtra("nfcTagUid", uid);
            startActivity(intent);
            finish();
        });
    }

    private void showError(String title, String message) {
        handling = false;
        tvInstruction.setText(title);
        tvStatus.setText(message);
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.colorError));
        progressScan.setVisibility(View.GONE);
        btnRetry.setVisibility(View.VISIBLE);
    }

    private void showEnableNfcDialog() {
        if (nfcDialog != null && nfcDialog.isShowing()) {
            return;
        }
        nfcDialog = new AlertDialog.Builder(this)
                .setTitle("NFC is turned off")
                .setMessage("Turn on NFC in your phone settings to scan tags.")
                .setPositiveButton("Open settings", (d, w) -> startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)))
                .setNegativeButton("Cancel", (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    // ── Pulse animation ──

    private void startPulse() {
        if (pulse != null) {
            return;
        }
        ObjectAnimator sx = ObjectAnimator.ofFloat(pulseRing, View.SCALE_X, 0.7f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(pulseRing, View.SCALE_Y, 0.7f, 1f);
        ObjectAnimator a = ObjectAnimator.ofFloat(pulseRing, View.ALPHA, 1f, 0.15f);
        for (ObjectAnimator o : new ObjectAnimator[] { sx, sy, a }) {
            o.setRepeatCount(ObjectAnimator.INFINITE);
            o.setRepeatMode(ObjectAnimator.RESTART);
        }
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy, a);
        set.setDuration(1400);
        set.setInterpolator(new AccelerateDecelerateInterpolator());
        set.start();
        pulse = set;
    }

    private void stopPulse() {
        if (pulse != null) {
            pulse.cancel();
            pulse = null;
        }
    }
}
