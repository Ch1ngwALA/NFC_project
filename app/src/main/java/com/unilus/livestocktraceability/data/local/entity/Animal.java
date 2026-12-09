package com.unilus.livestocktraceability.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "animals", indices = {
        @Index(value = "nfcTagId", unique = true),
        @Index("ownerId"),
        @Index("isSynced")
})
public class Animal {
    @PrimaryKey
    @NonNull
    private String animalId; // UUID format

    private String nfcTagId; // NFC tag UID
    private String localName; // Local/farmer-given name
    private String species; // cattle, goat, sheep, etc.
    private String breed; // Specific breed
    private String gender; // male, female
    private String dateOfBirth; // ISO 8601 format
    private String color; // Animal color/markings
    private String photoPath; // Local file path
    private String ownerId; // Current owner ID
    private String ownerName; // Current owner name
    private String ownerContact; // Owner phone number
    private String registrationDate; // ISO 8601 format
    private String currentLocation; // GPS coordinates or area name
    private boolean isSynced; // Sync status
    private long lastModified; // Timestamp
    private String notes; // Additional notes

    public Animal() {
        // Required by Firebase deserialization
    }

    @androidx.room.Ignore
    public Animal(@NonNull String animalId, String registrationDate) {
        this.animalId = animalId;
        this.registrationDate = registrationDate;
    }

    @NonNull
    public String getAnimalId() {
        return animalId;
    }

    public void setAnimalId(@NonNull String animalId) {
        this.animalId = animalId;
    }

    public String getNfcTagId() {
        return nfcTagId;
    }

    public void setNfcTagId(String nfcTagId) {
        this.nfcTagId = nfcTagId;
    }

    public String getLocalName() {
        return localName;
    }

    public void setLocalName(String localName) {
        this.localName = localName;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getBreed() {
        return breed;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getOwnerContact() {
        return ownerContact;
    }

    public void setOwnerContact(String ownerContact) {
        this.ownerContact = ownerContact;
    }

    @NonNull
    public String getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(@NonNull String registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getCurrentLocation() {
        return currentLocation;
    }

    public void setCurrentLocation(String currentLocation) {
        this.currentLocation = currentLocation;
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

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
