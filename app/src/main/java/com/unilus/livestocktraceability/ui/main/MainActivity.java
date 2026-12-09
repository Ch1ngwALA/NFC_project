package com.unilus.livestocktraceability.ui.main;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.ui.adapters.AnimalAdapter;
import com.unilus.livestocktraceability.ui.auth.AuthActivity;
import com.unilus.livestocktraceability.ui.detail.AnimalDetailActivity;
import com.unilus.livestocktraceability.ui.registration.AnimalRegistrationActivity;
import com.unilus.livestocktraceability.ui.scan.NFCScanActivity;
import com.unilus.livestocktraceability.ui.viewmodel.AnimalViewModel;
import com.unilus.livestocktraceability.ui.viewmodel.SyncViewModel;
import com.unilus.livestocktraceability.utils.auth.AccountManager;
import com.unilus.livestocktraceability.utils.security.AppLock;
import com.unilus.livestocktraceability.utils.sync.SyncManager;
import com.unilus.livestocktraceability.utils.sync.SyncStatusTracker;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends AppCompatActivity {
    private AnimalViewModel animalViewModel;
    private SyncViewModel syncViewModel;
    private AnimalAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyState;
    private TextView tvEmptyTitle, tvEmptyBody;
    private TextView tvStatAnimals, tvStatPending, tvGreeting;
    private TextView syncStatusText, syncActionText;
    private ImageView syncIcon;
    private TextInputEditText etSearch;

    private int totalAnimals = 0;
    private int pending = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setSupportActionBar(findViewById(R.id.toolbar));

        recyclerView = findViewById(R.id.animalRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        emptyState = findViewById(R.id.emptyState);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptyBody = findViewById(R.id.tvEmptyBody);
        tvStatAnimals = findViewById(R.id.tvStatAnimals);
        tvStatPending = findViewById(R.id.tvStatPending);
        tvGreeting = findViewById(R.id.tvGreeting);
        syncStatusText = findViewById(R.id.syncStatusText);
        syncActionText = findViewById(R.id.syncActionText);
        syncIcon = findViewById(R.id.syncIcon);
        etSearch = findViewById(R.id.etSearch);

        adapter = new AnimalAdapter();
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(animal -> {
            Intent intent = new Intent(this, AnimalDetailActivity.class);
            intent.putExtra("animalId", animal.getAnimalId());
            startActivity(intent);
        });

        animalViewModel = new ViewModelProvider(this).get(AnimalViewModel.class);
        syncViewModel = new ViewModelProvider(this).get(SyncViewModel.class);

        animalViewModel.getAllAnimals().observe(this, animals -> {
            adapter.setAnimals(animals);
            totalAnimals = animals == null ? 0 : animals.size();
            tvStatAnimals.setText(String.valueOf(totalAnimals));
            updateEmptyState();
        });
        syncViewModel.getPendingCount().observe(this, count -> {
            pending = count != null ? count : 0;
            tvStatPending.setText(String.valueOf(pending));
            renderSyncStatus();
        });
        syncViewModel.getSyncStatus().observe(this, status -> renderSyncStatus());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.scanCard).setOnClickListener(v -> startActivity(new Intent(this, NFCScanActivity.class)));
        findViewById(R.id.registerCard)
                .setOnClickListener(v -> startActivity(new Intent(this, AnimalRegistrationActivity.class)));
        findViewById(R.id.syncStatusLayout).setOnClickListener(v -> onSyncTapped());

        syncViewModel.scheduleSync();

        // Launched by tapping a tag while the app was closed
        if (savedInstanceState == null) {
            handleNfcIntent(getIntent());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderSyncStatus();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_account) {
            startActivity(new Intent(this, AuthActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_lock) {
            AppLock.get().lock();
            // Re-entering the foreground check happens on next start; trigger it now.
            startActivity(new Intent(this, com.unilus.livestocktraceability.ui.auth.LockActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNfcIntent(intent);
    }

    private void handleNfcIntent(Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {
            Intent scanIntent = new Intent(this, NFCScanActivity.class);
            scanIntent.setAction(action);
            if (intent.getExtras() != null) {
                scanIntent.putExtras(intent);
            }
            startActivity(scanIntent);
            // Consume it so rotation / resume doesn't re-open the scanner
            setIntent(new Intent(this, MainActivity.class));
        }
    }

    private void onSyncTapped() {
        if (!AccountManager.isSignedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            return;
        }
        if (syncViewModel.syncNow()) {
            Toast.makeText(this, "Syncing…", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "You're offline. Everything is saved on this phone and will sync when you're back online.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void updateEmptyState() {
        boolean listEmpty = adapter.getItemCount() == 0;
        emptyState.setVisibility(listEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(listEmpty ? View.GONE : View.VISIBLE);
        if (listEmpty) {
            boolean searching = etSearch.getText() != null && etSearch.getText().length() > 0;
            if (searching && totalAnimals > 0) {
                tvEmptyTitle.setText("No matches");
                tvEmptyBody.setText("Try a different name, species or ID.");
            } else {
                tvEmptyTitle.setText("No animals yet");
                tvEmptyBody.setText("Register your first animal, or scan an NFC tag to get started.");
            }
        }
    }

    private void renderSyncStatus() {
        String name = AccountManager.displayName();
        tvGreeting.setText(name != null ? "Hello, " + name : "Smallholder livestock records");

        boolean signedIn = AccountManager.isSignedIn();
        SyncStatusTracker.SyncStatus status = SyncStatusTracker.getSyncStatus().getValue();

        int icon;
        String text;
        String action;

        if (!signedIn) {
            icon = R.drawable.ic_cloud_off;
            text = "Saved on this phone only";
            action = "Sign in";
        } else if (status != null && status.getState() == SyncStatusTracker.SyncState.SYNCING) {
            icon = R.drawable.ic_sync;
            text = "Syncing…";
            action = "";
        } else if (status != null && status.getState() == SyncStatusTracker.SyncState.FAILED && pending > 0) {
            icon = R.drawable.ic_cloud_off;
            text = "Sync failed" + (status.getErrorMessage() != null ? ": " + status.getErrorMessage() : "");
            action = "Retry";
        } else if (!syncViewModel.isOnline()) {
            icon = R.drawable.ic_cloud_off;
            text = "Offline" + (pending > 0 ? " · " + pending + " waiting to sync" : "");
            action = "";
        } else if (pending > 0) {
            icon = R.drawable.ic_cloud;
            text = pending + " waiting to sync";
            action = "Sync now";
        } else {
            icon = R.drawable.ic_check_circle;
            long last = SyncManager.getLastSync(this);
            text = last > 0
                    ? "All synced · " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(last))
                    : "All synced";
            action = "";
        }
        syncIcon.setImageDrawable(ContextCompat.getDrawable(this, icon));
        syncStatusText.setText(text);
        syncActionText.setText(action);
        syncActionText.setVisibility(action.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
