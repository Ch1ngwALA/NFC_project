package com.unilus.livestocktraceability.data.model;

public class NFCTagData {
    private String animalId;
    private String registrationDate;
    private String ownerName;
    private String ownerContact;

    // Constructors
    public NFCTagData() {
    }

    public NFCTagData(String animalId, String registrationDate,
            String ownerName, String ownerContact) {
        this.animalId = animalId;
        this.registrationDate = registrationDate;
        this.ownerName = ownerName;
        this.ownerContact = ownerContact;
    }

    // Getters and setters
    public String getAnimalId() {
        return animalId;
    }

    public void setAnimalId(String animalId) {
        this.animalId = animalId;
    }

    public String getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(String date) {
        this.registrationDate = date;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String name) {
        this.ownerName = name;
    }

    public String getOwnerContact() {
        return ownerContact;
    }

    public void setOwnerContact(String contact) {
        this.ownerContact = contact;
    }

    // Hardware UID of the physical tag (not stored in the tag's text payload)
    private String tagUid;

    public String getTagUid() {
        return tagUid;
    }

    public void setTagUid(String tagUid) {
        this.tagUid = tagUid;
    }
}
