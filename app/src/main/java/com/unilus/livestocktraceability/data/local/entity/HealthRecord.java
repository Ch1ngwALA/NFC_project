package com.unilus.livestocktraceability.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "health_records", foreignKeys = @ForeignKey(entity = Animal.class, parentColumns = "animalId", childColumns = "animalId", onDelete = ForeignKey.CASCADE), indices = {
        @Index("animalId"),
        @Index("isSynced")
})
public class HealthRecord {
    @PrimaryKey
    @NonNull
    private String recordId; // UUID format

    @NonNull
    private String animalId; // Foreign key

    @NonNull
    private String recordType; // vaccination, treatment, checkup

    @NonNull
    private String eventDate; // ISO 8601 format

    private String treatmentType; // Type of treatment/vaccine
    private String medication; // Medication name
    private String dosage; // Dosage information
    private String veterinarianName; // Vet who performed treatment
    private String veterinarianContact;// Vet contact
    private String diagnosis; // Medical diagnosis
    private String nextDueDate; // For follow-ups
    private String notes; // Additional notes
    private boolean isSynced; // Sync status
    private long lastModified; // Timestamp

    public HealthRecord() {
        // Required by Firebase deserialization
    }

    @androidx.room.Ignore
    public HealthRecord(@NonNull String recordId, @NonNull String animalId, @NonNull String recordType,
            @NonNull String eventDate) {
        this.recordId = recordId;
        this.animalId = animalId;
        this.recordType = recordType;
        this.eventDate = eventDate;
    }

    @NonNull
    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(@NonNull String recordId) {
        this.recordId = recordId;
    }

    @NonNull
    public String getAnimalId() {
        return animalId;
    }

    public void setAnimalId(@NonNull String animalId) {
        this.animalId = animalId;
    }

    @NonNull
    public String getRecordType() {
        return recordType;
    }

    public void setRecordType(@NonNull String recordType) {
        this.recordType = recordType;
    }

    @NonNull
    public String getEventDate() {
        return eventDate;
    }

    public void setEventDate(@NonNull String eventDate) {
        this.eventDate = eventDate;
    }

    public String getTreatmentType() {
        return treatmentType;
    }

    public void setTreatmentType(String treatmentType) {
        this.treatmentType = treatmentType;
    }

    public String getMedication() {
        return medication;
    }

    public void setMedication(String medication) {
        this.medication = medication;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getVeterinarianName() {
        return veterinarianName;
    }

    public void setVeterinarianName(String veterinarianName) {
        this.veterinarianName = veterinarianName;
    }

    public String getVeterinarianContact() {
        return veterinarianContact;
    }

    public void setVeterinarianContact(String veterinarianContact) {
        this.veterinarianContact = veterinarianContact;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(String nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isSynced() {
        return isSynced;
    }

    public void setSynced(boolean synced) {
        isSynced = synced;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }
}
