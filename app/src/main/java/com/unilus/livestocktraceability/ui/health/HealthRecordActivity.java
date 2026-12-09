package com.unilus.livestocktraceability.ui.health;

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
import com.unilus.livestocktraceability.data.local.entity.HealthRecord;
import com.unilus.livestocktraceability.ui.adapters.HealthRecordAdapter;
import com.unilus.livestocktraceability.ui.common.DatePickerHelper;
import com.unilus.livestocktraceability.ui.viewmodel.HealthRecordViewModel;
import com.unilus.livestocktraceability.utils.ValidationUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class HealthRecordActivity extends AppCompatActivity {
    private HealthRecordViewModel viewModel;
    private HealthRecordAdapter adapter;
    private String animalId;
    private View emptyState;

    private static final String[] RECORD_TYPES = { "Vaccination", "Treatment", "Checkup" };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health_record);

        animalId = getIntent().getStringExtra("animalId");
        if (animalId == null || animalId.trim().isEmpty()) {
            Toast.makeText(this, "Error: No Animal ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbarHealth);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Health Records");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // RecyclerView
        RecyclerView rv = findViewById(R.id.rvHealthRecords);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setHasFixedSize(true);
        adapter = new HealthRecordAdapter();
        rv.setAdapter(adapter);

        emptyState = findViewById(R.id.emptyStateHealth);

        // ViewModel
        viewModel = new ViewModelProvider(this).get(HealthRecordViewModel.class);
        viewModel.getRecordsByAnimal(animalId).observe(this, records -> {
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
        findViewById(R.id.fabAddHealth).setOnClickListener(v -> showAddDialog());
    }

    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_health_record, null);

        // Set up spinner
        AutoCompleteTextView spinnerType = dialogView.findViewById(R.id.spinnerRecordType);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, RECORD_TYPES);
        spinnerType.setAdapter(typeAdapter);

        // Set default date to today
        TextInputEditText etDate = dialogView.findViewById(R.id.etEventDate);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        etDate.setText(today);

        TextInputEditText etTreatmentType = dialogView.findViewById(R.id.etTreatmentType);
        TextInputEditText etMedication = dialogView.findViewById(R.id.etMedication);
        TextInputEditText etDosage = dialogView.findViewById(R.id.etDosage);
        TextInputEditText etDiagnosis = dialogView.findViewById(R.id.etDiagnosis);
        TextInputEditText etVetName = dialogView.findViewById(R.id.etVetName);
        TextInputEditText etVetContact = dialogView.findViewById(R.id.etVetContact);
        TextInputEditText etNextDue = dialogView.findViewById(R.id.etNextDueDate);
        TextInputEditText etNotes = dialogView.findViewById(R.id.etNotes);
        DatePickerHelper.attach(this, etDate, "Event date");
        DatePickerHelper.attach(this, etNextDue, "Next due date");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btnCancelHealth).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSaveHealth).setOnClickListener(v -> {
            String recordType = spinnerType.getText().toString().trim();
            String eventDate = getText(etDate);

            // Validate required fields
            if (!ValidationUtils.isNotEmpty(recordType)) {
                spinnerType.setError("Record type is required");
                return;
            }
            if (!ValidationUtils.isNotEmpty(eventDate)) {
                etDate.setError("Date is required");
                return;
            }

            // Create record
            HealthRecord record = new HealthRecord(
                    UUID.randomUUID().toString(),
                    animalId,
                    recordType.toLowerCase(),
                    eventDate);
            record.setTreatmentType(ValidationUtils.sanitizeInput(getText(etTreatmentType)));
            record.setMedication(ValidationUtils.sanitizeInput(getText(etMedication)));
            record.setDosage(ValidationUtils.sanitizeInput(getText(etDosage)));
            record.setDiagnosis(ValidationUtils.sanitizeInput(getText(etDiagnosis)));
            record.setVeterinarianName(ValidationUtils.sanitizeInput(getText(etVetName)));
            record.setVeterinarianContact(ValidationUtils.sanitizeInput(getText(etVetContact)));
            record.setNextDueDate(ValidationUtils.sanitizeInput(getText(etNextDue)));
            record.setNotes(ValidationUtils.sanitizeInput(getText(etNotes)));
            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);

            viewModel.insert(record);
            Toast.makeText(this, "Health record added", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private String getText(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
