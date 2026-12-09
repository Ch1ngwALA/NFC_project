package com.unilus.livestocktraceability.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "movement_records", foreignKeys = @ForeignKey(entity = Animal.class, parentColumns = "animalId", childColumns = "animalId", onDelete = ForeignKey.CASCADE), indices = {
        @Index("animalId"),
        @Index("isSynced")
})
public class MovementRecord {
    @PrimaryKey
    @NonNull
    private String movementId; // UUID format

    @NonNull
    private String animalId; // Foreign key

    @NonNull
    private String movementType; // transfer, sale, slaughter, death

    @NonNull
    private String movementDate; // ISO 8601 format

    private String fromLocation; // Origin location
    private String toLocation; // Destination location
    private String fromOwnerId; // Previous owner
    private String fromOwnerName; // Previous owner name
    private String toOwnerId; // New owner
    private String toOwnerName; // New owner name
    private String toOwnerContact; // New owner contact
    private double salePrice; // If applicable (ZMW)
    private String purpose; // Purpose of movement
    private String notes; // Additional notes
    private boolean isSynced; // Sync status
    private long lastModified; // Timestamp

    public MovementRecord() {
        // Required by Firebase deserialization
    }

    @androidx.room.Ignore
    public MovementRecord(@NonNull String movementId, @NonNull String animalId, @NonNull String movementType,
            @NonNull String movementDate) {
        this.movementId = movementId;
        this.animalId = animalId;
        this.movementType = movementType;
        this.movementDate = movementDate;
    }

    @NonNull
    public String getMovementId() {
        return movementId;
    }

    public void setMovementId(@NonNull String movementId) {
        this.movementId = movementId;
    }

    @NonNull
    public String getAnimalId() {
        return animalId;
    }

    public void setAnimalId(@NonNull String animalId) {
        this.animalId = animalId;
    }

    @NonNull
    public String getMovementType() {
        return movementType;
    }

    public void setMovementType(@NonNull String movementType) {
        this.movementType = movementType;
    }

    @NonNull
    public String getMovementDate() {
        return movementDate;
    }

    public void setMovementDate(@NonNull String movementDate) {
        this.movementDate = movementDate;
    }

    public String getFromLocation() {
        return fromLocation;
    }

    public void setFromLocation(String fromLocation) {
        this.fromLocation = fromLocation;
    }

    public String getToLocation() {
        return toLocation;
    }

    public void setToLocation(String toLocation) {
        this.toLocation = toLocation;
    }

    public String getFromOwnerId() {
        return fromOwnerId;
    }

    public void setFromOwnerId(String fromOwnerId) {
        this.fromOwnerId = fromOwnerId;
    }

    public String getFromOwnerName() {
        return fromOwnerName;
    }

    public void setFromOwnerName(String fromOwnerName) {
        this.fromOwnerName = fromOwnerName;
    }

    public String getToOwnerId() {
        return toOwnerId;
    }

    public void setToOwnerId(String toOwnerId) {
        this.toOwnerId = toOwnerId;
    }

    public String getToOwnerName() {
        return toOwnerName;
    }

    public void setToOwnerName(String toOwnerName) {
        this.toOwnerName = toOwnerName;
    }

    public String getToOwnerContact() {
        return toOwnerContact;
    }

    public void setToOwnerContact(String toOwnerContact) {
        this.toOwnerContact = toOwnerContact;
    }

    public double getSalePrice() {
        return salePrice;
    }

    public void setSalePrice(double salePrice) {
        this.salePrice = salePrice;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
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
