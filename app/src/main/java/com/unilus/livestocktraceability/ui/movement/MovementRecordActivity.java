package com.unilus.livestocktraceability.ui.movement;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;
import com.unilus.livestocktraceability.ui.adapters.MovementRecordAdapter;
import com.unilus.livestocktraceability.ui.common.DatePickerHelper;
import com.unilus.livestocktraceability.ui.viewmodel.AnimalViewModel;
import com.unilus.livestocktraceability.ui.viewmodel.MovementViewModel;
import com.unilus.livestocktraceability.utils.ValidationUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class MovementRecordActivity extends AppCompatActivity {
    private MovementViewModel viewModel;
    private MovementRecordAdapter adapter;
    private String animalId;
    private View emptyState;

    private static final String[] MOVEMENT_TYPES = { "Transfer", "Sale", "Slaughter", "Death" };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movement_record);

        animalId = getIntent().getStringExtra("animalId");
        if (animalId == null || animalId.trim().isEmpty()) {
            Toast.makeText(this, "Error: No Animal ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbarMovement);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Movement History");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // RecyclerView
        RecyclerView rv = findViewById(R.id.rvMovements);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setHasFixedSize(true);
        adapter = new MovementRecordAdapter();
        rv.setAdapter(adapter);

        emptyState = findViewById(R.id.emptyStateMovement);

        // ViewModel
        viewModel = new ViewModelProvider(this).get(MovementViewModel.class);
        viewModel.getMovementsByAnimal(animalId).observe(this, records -> {
            adapter.setRecords(records);
            if (records == null || records.isEmpty()) {
                emptyState.setVisibility(View.VISIBLE);
                rv.setVisibility(View.GONE);
            } else {
                emptyState.setVisibility(View.GONE);
                rv.setVisibility(View.VISIBLE);
            }
        });

        // FAB
        findViewById(R.id.fabAddMovement).setOnClickListener(v -> showAddDialog());
    }

    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_movement, null);

        // Set up spinner
        AutoCompleteTextView spinnerType = dialogView.findViewById(R.id.spinnerMoveType);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, MOVEMENT_TYPES);
        spinnerType.setAdapter(typeAdapter);

        // Default date
        TextInputEditText etDate = dialogView.findViewById(R.id.etMoveDate);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        etDate.setText(today);

        TextInputEditText etFromLoc = dialogView.findViewById(R.id.etFromLocation);
        TextInputEditText etToLoc = dialogView.findViewById(R.id.etToLocation);
        TextInputEditText etToOwner = dialogView.findViewById(R.id.etToOwnerName);
        TextInputEditText etToContact = dialogView.findViewById(R.id.etToOwnerContact);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etSalePrice);
        TextInputEditText etPurpose = dialogView.findViewById(R.id.etPurpose);
        TextInputEditText etNotes = dialogView.findViewById(R.id.etMoveNotes);
        DatePickerHelper.attach(this, etDate, "Movement date");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btnCancelMove).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSaveMove).setOnClickListener(v -> {
            String moveType = spinnerType.getText().toString().trim();
            String moveDate = getText(etDate);

            if (!ValidationUtils.isNotEmpty(moveType)) {
                spinnerType.setError("Movement type is required");
                return;
            }
            if (!ValidationUtils.isNotEmpty(moveDate)) {
                etDate.setError("Date is required");
                return;
            }

            MovementRecord record = new MovementRecord(
                    UUID.randomUUID().toString(),
                    animalId,
                    moveType.toLowerCase(),
                    moveDate);
            record.setFromLocation(ValidationUtils.sanitizeInput(getText(etFromLoc)));
            record.setToLocation(ValidationUtils.sanitizeInput(getText(etToLoc)));
            record.setToOwnerName(ValidationUtils.sanitizeInput(getText(etToOwner)));
            record.setToOwnerContact(ValidationUtils.sanitizeInput(getText(etToContact)));
            record.setPurpose(ValidationUtils.sanitizeInput(getText(etPurpose)));
            record.setNotes(ValidationUtils.sanitizeInput(getText(etNotes)));

            // Sale price
            String priceStr = getText(etPrice);
            if (!priceStr.isEmpty()) {
                try {
                    record.setSalePrice(Double.parseDouble(priceStr));
                } catch (NumberFormatException ignored) {
                }
            }

            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);

            viewModel.insert(record);
            // A transfer or sale changes who holds the animal and where it is
            new ViewModelProvider(this).get(AnimalViewModel.class).applyMovement(animalId, record);
            Toast.makeText(this, "Movement record added", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private String getText(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
