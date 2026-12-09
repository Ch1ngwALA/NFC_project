# Technical Software Document
## NFC-Enabled Livestock Traceability System for Smallholder Farms

**Project:** NFC-Enabled Livestock Traceability System  
**Developer:** Chingwala Musukwa (BIT1622089)  
**Supervisor:** Mr. Paul Sikalinda  
**Institution:** University of Lusaka  
**Document Version:** 1.0  
**Last Updated:** February 16, 2026  

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [System Overview](#2-system-overview)
3. [System Architecture](#3-system-architecture)
4. [Technology Stack](#4-technology-stack)
5. [Database Design](#5-database-design)
6. [NFC Implementation](#6-nfc-implementation)
7. [API Specifications](#7-api-specifications)
8. [User Interface Design](#8-user-interface-design)
9. [Security Architecture](#9-security-architecture)
10. [Offline-First Architecture](#10-offline-first-architecture)
11. [Data Synchronization](#11-data-synchronization)
12. [Testing Strategy](#12-testing-strategy)
13. [Deployment Architecture](#13-deployment-architecture)
14. [Development Guidelines](#14-development-guidelines)
15. [Performance Requirements](#15-performance-requirements)
16. [Appendices](#16-appendices)

---

## 1. Executive Summary

### 1.1 Purpose
This document provides comprehensive technical specifications for the NFC-Enabled Livestock Traceability System designed for smallholder farmers in Zambia. It serves as the primary reference for developers, testers, and system administrators.

### 1.2 Scope
The system enables:
- Digital identification of livestock using NFC technology
- Offline-first mobile application for data capture
- Cloud synchronization for data management
- Health record tracking
- Movement and ownership tracking

### 1.3 Intended Audience
- Software developers
- System architects
- QA testers
- Technical supervisors
- Future maintainers

---

## 2. System Overview

### 2.1 System Description
The NFC-Enabled Livestock Traceability System is a mobile-first application that leverages Near Field Communication (NFC) technology to create digital identities for individual livestock. The system operates primarily offline with periodic cloud synchronization.

### 2.2 Key Features
- **Animal Registration**: Register new animals with unique NFC identifiers
- **NFC Tag Reading/Writing**: Read and write data to ISO 15693 compliant NFC tags
- **Health Records Management**: Track vaccinations, treatments, and medical history
- **Movement Tracking**: Log animal movements and ownership transfers
- **Offline Operation**: Full functionality without internet connectivity
- **Cloud Synchronization**: Automatic sync when connectivity is available
- **Photo Management**: Capture and store animal photos
- **Search and Filter**: Query animals by various criteria

### 2.3 System Constraints
- Must work on Android 7.0 (API Level 24) and above
- Must function completely offline
- Must support low-end devices (minimum 2GB RAM)
- Must work in areas with intermittent connectivity (2G/3G networks)
- Maximum sync data: 5MB per session
- Battery efficiency: < 5% per hour of active use

---

## 3. System Architecture

### 3.1 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     PRESENTATION LAYER                       │
│  ┌──────────────────────────────────────────────────────┐  │
│  │         Android Mobile Application (Java)             │  │
│  │  - Activities/Fragments                               │  │
│  │  - ViewModels (MVVM Pattern)                         │  │
│  │  - UI Components                                      │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            ↕
┌─────────────────────────────────────────────────────────────┐
│                     APPLICATION LAYER                        │
│  ┌──────────────────────────────────────────────────────┐  │
│  │              Business Logic Layer                     │  │
│  │  - Repository Pattern                                 │  │
│  │  - Use Cases                                          │  │
│  │  - Data Validation                                    │  │
│  │  - Sync Manager                                       │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            ↕
┌─────────────────────────────────────────────────────────────┐
│                       DATA LAYER                             │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐│
│  │   Local DB      │  │   NFC Handler   │  │  File Store ││
│  │   (SQLite)      │  │   (Android NFC) │  │  (Images)   ││
│  │   - Room        │  │                 │  │             ││
│  └─────────────────┘  └─────────────────┘  └─────────────┘│
└─────────────────────────────────────────────────────────────┘
                            ↕ (When online)
┌─────────────────────────────────────────────────────────────┐
│                      CLOUD LAYER                             │
│  ┌──────────────────────────────────────────────────────┐  │
│  │            Firebase Backend Services                  │  │
│  │  - Firestore/Realtime Database                       │  │
│  │  - Firebase Storage (Images)                         │  │
│  │  - Firebase Authentication                           │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                            ↕
┌─────────────────────────────────────────────────────────────┐
│                     PHYSICAL LAYER                           │
│  ┌──────────────────────────────────────────────────────┐  │
│  │         NFC Tags (ISO 15693 - NTAG213)               │  │
│  │  - 144 bytes user memory                             │  │
│  │  - 888-bit UID                                       │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

### 3.2 Architectural Patterns

#### 3.2.1 MVVM (Model-View-ViewModel)
```
View (Activity/Fragment)
    ↓ observes
ViewModel (LiveData/StateFlow)
    ↓ uses
Repository (Data abstraction)
    ↓ accesses
Data Sources (Room DB, Firebase, NFC)
```

#### 3.2.2 Repository Pattern
Provides a clean API for data access, abstracting the source of data from the rest of the application.

#### 3.2.3 Offline-First Pattern
All data operations target local database first, with background sync to cloud.

### 3.3 Component Diagram

```
┌────────────────────────────────────────────────────────┐
│                   Mobile Application                    │
│                                                         │
│  ┌─────────────────────────────────────────────────┐  │
│  │              UI Components                       │  │
│  │  • MainActivity                                  │  │
│  │  • AnimalRegistrationActivity                   │  │
│  │  • AnimalDetailActivity                         │  │
│  │  • HealthRecordActivity                         │  │
│  │  • NFCScanActivity                              │  │
│  └─────────────────────────────────────────────────┘  │
│                        ↓                                │
│  ┌─────────────────────────────────────────────────┐  │
│  │              ViewModels                          │  │
│  │  • AnimalViewModel                               │  │
│  │  • HealthRecordViewModel                        │  │
│  │  • SyncViewModel                                │  │
│  └─────────────────────────────────────────────────┘  │
│                        ↓                                │
│  ┌─────────────────────────────────────────────────┐  │
│  │              Repositories                        │  │
│  │  • AnimalRepository                              │  │
│  │  • HealthRecordRepository                       │  │
│  │  • MovementRepository                           │  │
│  │  • SyncRepository                               │  │
│  └─────────────────────────────────────────────────┘  │
│                        ↓                                │
│  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │
│  │ Room DB  │  │   NFC    │  │  Firebase SDK    │   │
│  │  DAO     │  │ Manager  │  │                  │   │
│  └──────────┘  └──────────┘  └──────────────────┘   │
└────────────────────────────────────────────────────────┘
```

---

## 4. Technology Stack

### 4.1 Mobile Application

| Component | Technology | Version | Purpose |
|-----------|-----------|---------|---------|
| **Platform** | Android | 7.0+ (API 24+) | Mobile OS |
| **Language** | Java | 8 | Primary development language |
| **IDE** | Android Studio | Latest | Development environment |
| **Build System** | Gradle | 7.x | Build automation |
| **UI Framework** | Android SDK | Latest | Native UI components |
| **Architecture** | MVVM | - | Design pattern |

### 4.2 Database & Storage

| Component | Technology | Purpose |
|-----------|-----------|---------|
| **Local Database** | SQLite via Room | Offline data persistence |
| **ORM** | Room Persistence Library 2.5+ | Database abstraction |
| **Local Files** | Android File System | Image storage |
| **Cloud Database** | Firebase Firestore | Cloud data storage |
| **Cloud Storage** | Firebase Storage | Cloud image storage |

### 4.3 NFC Technology

| Specification | Value |
|--------------|-------|
| **NFC Standard** | ISO 15693 |
| **Tag Type** | NTAG213 |
| **Memory** | 144 bytes user memory |
| **UID** | 7-byte unique identifier |
| **Frequency** | 13.56 MHz |
| **Read Distance** | Up to 10cm |

### 4.4 Backend Services

| Service | Technology | Purpose |
|---------|-----------|---------|
| **Authentication** | Firebase Auth | User authentication |
| **Database** | Cloud Firestore | NoSQL cloud database |
| **Storage** | Firebase Storage | File storage |
| **Analytics** | Firebase Analytics | Usage tracking (optional) |

### 4.5 Development Tools

| Tool | Purpose |
|------|---------|
| **Git** | Version control |
| **GitHub** | Code repository |
| **Android Debug Bridge (ADB)** | Device testing |
| **Firebase Console** | Backend management |
| **Android Profiler** | Performance monitoring |

### 4.6 Testing Tools

| Tool | Purpose |
|------|---------|
| **JUnit 4** | Unit testing |
| **Espresso** | UI testing |
| **Mockito** | Mocking framework |
| **Robolectric** | Android unit tests |

---

## 5. Database Design

### 5.1 Local Database Schema (SQLite via Room)

#### 5.1.1 Entity: Animal

```java
@Entity(tableName = "animals")
public class Animal {
    @PrimaryKey
    @NonNull
    private String animalId;           // UUID format
    
    private String nfcTagId;           // NFC tag UID
    private String localName;          // Local/farmer-given name
    private String species;            // cattle, goat, sheep, etc.
    private String breed;              // Specific breed
    private String gender;             // male, female
    private String dateOfBirth;        // ISO 8601 format
    private String color;              // Animal color/markings
    private String photoPath;          // Local file path
    private String ownerId;            // Current owner ID
    private String ownerName;          // Current owner name
    private String ownerContact;       // Owner phone number
    private String registrationDate;   // ISO 8601 format
    private String currentLocation;    // GPS coordinates or area name
    private boolean isSynced;          // Sync status
    private long lastModified;         // Timestamp
    private String notes;              // Additional notes
    
    // Getters and setters...
}
```

**Table Structure:**
```sql
CREATE TABLE animals (
    animalId TEXT PRIMARY KEY NOT NULL,
    nfcTagId TEXT UNIQUE,
    localName TEXT,
    species TEXT NOT NULL,
    breed TEXT,
    gender TEXT,
    dateOfBirth TEXT,
    color TEXT,
    photoPath TEXT,
    ownerId TEXT,
    ownerName TEXT,
    ownerContact TEXT,
    registrationDate TEXT NOT NULL,
    currentLocation TEXT,
    isSynced INTEGER DEFAULT 0,
    lastModified INTEGER,
    notes TEXT
);
```

#### 5.1.2 Entity: HealthRecord

```java
@Entity(tableName = "health_records",
        foreignKeys = @ForeignKey(
            entity = Animal.class,
            parentColumns = "animalId",
            childColumns = "animalId",
            onDelete = ForeignKey.CASCADE
        ))
public class HealthRecord {
    @PrimaryKey
    @NonNull
    private String recordId;           // UUID format
    
    private String animalId;           // Foreign key
    private String recordType;         // vaccination, treatment, checkup
    private String eventDate;          // ISO 8601 format
    private String treatmentType;      // Type of treatment/vaccine
    private String medication;         // Medication name
    private String dosage;             // Dosage information
    private String veterinarianName;   // Vet who performed treatment
    private String veterinarianContact;// Vet contact
    private String diagnosis;          // Medical diagnosis
    private String nextDueDate;        // For follow-ups
    private String notes;              // Additional notes
    private boolean isSynced;          // Sync status
    private long lastModified;         // Timestamp
    
    // Getters and setters...
}
```

**Table Structure:**
```sql
CREATE TABLE health_records (
    recordId TEXT PRIMARY KEY NOT NULL,
    animalId TEXT NOT NULL,
    recordType TEXT NOT NULL,
    eventDate TEXT NOT NULL,
    treatmentType TEXT,
    medication TEXT,
    dosage TEXT,
    veterinarianName TEXT,
    veterinarianContact TEXT,
    diagnosis TEXT,
    nextDueDate TEXT,
    notes TEXT,
    isSynced INTEGER DEFAULT 0,
    lastModified INTEGER,
    FOREIGN KEY (animalId) REFERENCES animals(animalId) ON DELETE CASCADE
);
```

#### 5.1.3 Entity: MovementRecord

```java
@Entity(tableName = "movement_records",
        foreignKeys = @ForeignKey(
            entity = Animal.class,
            parentColumns = "animalId",
            childColumns = "animalId",
            onDelete = ForeignKey.CASCADE
        ))
public class MovementRecord {
    @PrimaryKey
    @NonNull
    private String movementId;         // UUID format
    
    private String animalId;           // Foreign key
    private String movementType;       // transfer, sale, slaughter, death
    private String movementDate;       // ISO 8601 format
    private String fromLocation;       // Origin location
    private String toLocation;         // Destination location
    private String fromOwnerId;        // Previous owner
    private String fromOwnerName;      // Previous owner name
    private String toOwnerId;          // New owner
    private String toOwnerName;        // New owner name
    private String toOwnerContact;     // New owner contact
    private double salePrice;          // If applicable (ZMW)
    private String purpose;            // Purpose of movement
    private String notes;              // Additional notes
    private boolean isSynced;          // Sync status
    private long lastModified;         // Timestamp
    
    // Getters and setters...
}
```

**Table Structure:**
```sql
CREATE TABLE movement_records (
    movementId TEXT PRIMARY KEY NOT NULL,
    animalId TEXT NOT NULL,
    movementType TEXT NOT NULL,
    movementDate TEXT NOT NULL,
    fromLocation TEXT,
    toLocation TEXT,
    fromOwnerId TEXT,
    fromOwnerName TEXT,
    toOwnerId TEXT,
    toOwnerName TEXT,
    toOwnerContact TEXT,
    salePrice REAL,
    purpose TEXT,
    notes TEXT,
    isSynced INTEGER DEFAULT 0,
    lastModified INTEGER,
    FOREIGN KEY (animalId) REFERENCES animals(animalId) ON DELETE CASCADE
);
```

#### 5.1.4 Entity: SyncQueue

```java
@Entity(tableName = "sync_queue")
public class SyncQueueItem {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String entityType;         // animal, health_record, movement
    private String entityId;           // ID of the entity to sync
    private String operation;          // insert, update, delete
    private long timestamp;            // When queued
    private int retryCount;            // Number of sync attempts
    private String errorMessage;       // Last error if any
    
    // Getters and setters...
}
```

### 5.2 Database Access Objects (DAOs)

#### 5.2.1 AnimalDao

```java
@Dao
public interface AnimalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Animal animal);
    
    @Update
    void update(Animal animal);
    
    @Delete
    void delete(Animal animal);
    
    @Query("SELECT * FROM animals WHERE animalId = :animalId")
    LiveData<Animal> getAnimalById(String animalId);
    
    @Query("SELECT * FROM animals WHERE nfcTagId = :nfcTagId")
    Animal getAnimalByNfcTag(String nfcTagId);
    
    @Query("SELECT * FROM animals ORDER BY registrationDate DESC")
    LiveData<List<Animal>> getAllAnimals();
    
    @Query("SELECT * FROM animals WHERE isSynced = 0")
    List<Animal> getUnsyncedAnimals();
    
    @Query("SELECT * FROM animals WHERE species = :species")
    LiveData<List<Animal>> getAnimalsBySpecies(String species);
    
    @Query("SELECT * FROM animals WHERE ownerId = :ownerId")
    LiveData<List<Animal>> getAnimalsByOwner(String ownerId);
    
    @Query("UPDATE animals SET isSynced = 1 WHERE animalId = :animalId")
    void markAsSynced(String animalId);
}
```

#### 5.2.2 HealthRecordDao

```java
@Dao
public interface HealthRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(HealthRecord record);
    
    @Update
    void update(HealthRecord record);
    
    @Delete
    void delete(HealthRecord record);
    
    @Query("SELECT * FROM health_records WHERE animalId = :animalId ORDER BY eventDate DESC")
    LiveData<List<HealthRecord>> getRecordsByAnimal(String animalId);
    
    @Query("SELECT * FROM health_records WHERE isSynced = 0")
    List<HealthRecord> getUnsyncedRecords();
    
    @Query("SELECT * FROM health_records WHERE recordType = :type")
    LiveData<List<HealthRecord>> getRecordsByType(String type);
    
    @Query("UPDATE health_records SET isSynced = 1 WHERE recordId = :recordId")
    void markAsSynced(String recordId);
}
```

### 5.3 Cloud Database Schema (Firebase Firestore)

#### 5.3.1 Collections Structure

```
/animals/{animalId}
    - animalId: string
    - nfcTagId: string
    - localName: string
    - species: string
    - breed: string
    - gender: string
    - dateOfBirth: timestamp
    - color: string
    - photoUrl: string (Firebase Storage URL)
    - ownerId: string
    - ownerName: string
    - ownerContact: string
    - registrationDate: timestamp
    - currentLocation: geopoint
    - lastModified: timestamp
    - notes: string

/animals/{animalId}/healthRecords/{recordId}
    - recordId: string
    - recordType: string
    - eventDate: timestamp
    - treatmentType: string
    - medication: string
    - dosage: string
    - veterinarianName: string
    - veterinarianContact: string
    - diagnosis: string
    - nextDueDate: timestamp
    - notes: string
    - lastModified: timestamp

/animals/{animalId}/movements/{movementId}
    - movementId: string
    - movementType: string
    - movementDate: timestamp
    - fromLocation: string
    - toLocation: string
    - fromOwnerId: string
    - fromOwnerName: string
    - toOwnerId: string
    - toOwnerName: string
    - toOwnerContact: string
    - salePrice: number
    - purpose: string
    - notes: string
    - lastModified: timestamp

/users/{userId}
    - userId: string
    - name: string
    - phoneNumber: string
    - role: string (farmer, vet, admin)
    - location: string
    - registrationDate: timestamp
```

### 5.4 Database Indices

```sql
-- Local Database Indices
CREATE INDEX idx_animals_nfc ON animals(nfcTagId);
CREATE INDEX idx_animals_owner ON animals(ownerId);
CREATE INDEX idx_animals_sync ON animals(isSynced);
CREATE INDEX idx_health_animal ON health_records(animalId);
CREATE INDEX idx_health_sync ON health_records(isSynced);
CREATE INDEX idx_movement_animal ON movement_records(animalId);
CREATE INDEX idx_movement_sync ON movement_records(isSynced);
```

---

## 6. NFC Implementation

### 6.1 NFC Tag Specifications

#### 6.1.1 Hardware Specifications
- **Tag Type**: NTAG213 (NFC Forum Type 2)
- **Standard**: ISO/IEC 14443 Type A
- **Operating Frequency**: 13.56 MHz
- **Memory Structure**:
  - Total memory: 180 bytes
  - User memory: 144 bytes
  - UID: 7 bytes
  - Read/Write capability
- **Data Retention**: 10 years
- **Write Endurance**: 100,000 cycles
- **Operating Temperature**: -25°C to +50°C

#### 6.1.2 Data Structure on NFC Tag

```
NFC Tag Memory Layout (144 bytes user memory):

Bytes 0-35:   Animal ID (UUID format, 36 characters)
Bytes 36-43:  Registration Date (ISO 8601, 8 characters)
Bytes 44-79:  Owner Name (36 characters max)
Bytes 80-91:  Owner Contact (12 characters)
Bytes 92-143: Reserved for future use (52 bytes)

Example:
"a1b2c3d4-5e6f-7g8h-9i0j-k1l2m3n4o5p6" // Animal ID
"20260216"                               // Registration Date
"John Musonda Farmer                   " // Owner Name (padded)
"260977123456"                           // Phone Number
[Reserved]                               // Future use
```

### 6.2 NFC Manager Class

```java
public class NFCManager {
    private NfcAdapter nfcAdapter;
    private Context context;
    
    public NFCManager(Context context) {
        this.context = context;
        this.nfcAdapter = NfcAdapter.getDefaultAdapter(context);
    }
    
    /**
     * Check if device supports NFC
     */
    public boolean isNFCSupported() {
        return nfcAdapter != null;
    }
    
    /**
     * Check if NFC is enabled
     */
    public boolean isNFCEnabled() {
        return nfcAdapter != null && nfcAdapter.isEnabled();
    }
    
    /**
     * Read data from NFC tag
     */
    public NFCTagData readFromTag(Tag tag) throws IOException {
        Ndef ndef = Ndef.get(tag);
        if (ndef == null) {
            throw new IOException("Tag does not support NDEF format");
        }
        
        ndef.connect();
        try {
            NdefMessage ndefMessage = ndef.getNdefMessage();
            if (ndefMessage == null) {
                throw new IOException("No NDEF message found on tag");
            }
            
            NdefRecord[] records = ndefMessage.getRecords();
            if (records.length == 0) {
                throw new IOException("No records found in NDEF message");
            }
            
            String payload = new String(records[0].getPayload(), StandardCharsets.UTF_8);
            return parseNFCPayload(payload);
            
        } finally {
            ndef.close();
        }
    }
    
    /**
     * Write data to NFC tag
     */
    public boolean writeToTag(Tag tag, NFCTagData data) throws IOException {
        Ndef ndef = Ndef.get(tag);
        if (ndef == null) {
            throw new IOException("Tag does not support NDEF format");
        }
        
        ndef.connect();
        try {
            if (!ndef.isWritable()) {
                throw new IOException("Tag is not writable");
            }
            
            String payload = formatNFCPayload(data);
            NdefRecord record = createTextRecord(payload);
            NdefMessage message = new NdefMessage(new NdefRecord[]{record});
            
            ndef.writeNdefMessage(message);
            return true;
            
        } finally {
            ndef.close();
        }
    }
    
    /**
     * Create NDEF text record
     */
    private NdefRecord createTextRecord(String text) {
        byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
        byte[] languageBytes = Locale.getDefault().getLanguage().getBytes(StandardCharsets.US_ASCII);
        
        int languageLength = languageBytes.length;
        int textLength = textBytes.length;
        byte[] payload = new byte[1 + languageLength + textLength];
        
        payload[0] = (byte) languageLength;
        System.arraycopy(languageBytes, 0, payload, 1, languageLength);
        System.arraycopy(textBytes, 0, payload, 1 + languageLength, textLength);
        
        return new NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_TEXT, new byte[0], payload);
    }
    
    /**
     * Parse NFC payload
     */
    private NFCTagData parseNFCPayload(String payload) {
        NFCTagData data = new NFCTagData();
        
        if (payload.length() >= 36) {
            data.setAnimalId(payload.substring(0, 36).trim());
        }
        if (payload.length() >= 44) {
            data.setRegistrationDate(payload.substring(36, 44).trim());
        }
        if (payload.length() >= 80) {
            data.setOwnerName(payload.substring(44, 80).trim());
        }
        if (payload.length() >= 92) {
            data.setOwnerContact(payload.substring(80, 92).trim());
        }
        
        return data;
    }
    
    /**
     * Format data for NFC tag
     */
    private String formatNFCPayload(NFCTagData data) {
        StringBuilder payload = new StringBuilder();
        
        // Animal ID (36 chars)
        payload.append(String.format("%-36s", data.getAnimalId()));
        
        // Registration Date (8 chars)
        payload.append(String.format("%-8s", data.getRegistrationDate()));
        
        // Owner Name (36 chars)
        payload.append(String.format("%-36s", data.getOwnerName()));
        
        // Owner Contact (12 chars)
        payload.append(String.format("%-12s", data.getOwnerContact()));
        
        // Pad remaining space
        while (payload.length() < 144) {
            payload.append(" ");
        }
        
        return payload.toString();
    }
}
```

### 6.3 NFCTagData Model

```java
public class NFCTagData {
    private String animalId;
    private String registrationDate;
    private String ownerName;
    private String ownerContact;
    
    // Constructors
    public NFCTagData() {}
    
    public NFCTagData(String animalId, String registrationDate, 
                     String ownerName, String ownerContact) {
        this.animalId = animalId;
        this.registrationDate = registrationDate;
        this.ownerName = ownerName;
        this.ownerContact = ownerContact;
    }
    
    // Getters and setters
    public String getAnimalId() { return animalId; }
    public void setAnimalId(String animalId) { this.animalId = animalId; }
    
    public String getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(String date) { this.registrationDate = date; }
    
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String name) { this.ownerName = name; }
    
    public String getOwnerContact() { return ownerContact; }
    public void setOwnerContact(String contact) { this.ownerContact = contact; }
}
```

### 6.4 NFC Read Activity Implementation

```java
public class NFCScanActivity extends AppCompatActivity {
    private NfcAdapter nfcAdapter;
    private NFCManager nfcManager;
    private PendingIntent pendingIntent;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nfc_scan);
        
        nfcManager = new NFCManager(this);
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        
        if (!nfcManager.isNFCSupported()) {
            Toast.makeText(this, "NFC not supported", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        
        if (!nfcManager.isNFCEnabled()) {
            showEnableNFCDialog();
        }
        
        pendingIntent = PendingIntent.getActivity(
            this, 0,
            new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_MUTABLE
        );
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (nfcAdapter != null) {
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
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        
        if (NfcAdapter.ACTION_TAG_DISCOVERED.equals(intent.getAction()) ||
            NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.getAction())) {
            
            Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
            if (tag != null) {
                handleNFCTag(tag);
            }
        }
    }
    
    private void handleNFCTag(Tag tag) {
        try {
            NFCTagData data = nfcManager.readFromTag(tag);
            onTagReadSuccess(data);
        } catch (IOException e) {
            onTagReadError(e.getMessage());
        }
    }
    
    private void onTagReadSuccess(NFCTagData data) {
        // Handle successful read
        Intent resultIntent = new Intent();
        resultIntent.putExtra("animalId", data.getAnimalId());
        setResult(RESULT_OK, resultIntent);
        finish();
    }
    
    private void onTagReadError(String error) {
        Toast.makeText(this, "Error reading tag: " + error, Toast.LENGTH_LONG).show();
    }
    
    private void showEnableNFCDialog() {
        new AlertDialog.Builder(this)
            .setTitle("NFC Disabled")
            .setMessage("Please enable NFC in your device settings")
            .setPositiveButton("Settings", (dialog, which) -> {
                startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
            })
            .setNegativeButton("Cancel", (dialog, which) -> finish())
            .show();
    }
}
```

---

## 7. API Specifications

### 7.1 Repository Layer APIs

#### 7.1.1 AnimalRepository

```java
public class AnimalRepository {
    private final AnimalDao animalDao;
    private final FirebaseFirestore firestore;
    private final LiveData<List<Animal>> allAnimals;
    
    public AnimalRepository(Application application) {
        AppDatabase db = AppDatabase.getInstance(application);
        animalDao = db.animalDao();
        firestore = FirebaseFirestore.getInstance();
        allAnimals = animalDao.getAllAnimals();
    }
    
    // Insert animal
    public void insert(Animal animal) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            animalDao.insert(animal);
        });
    }
    
    // Update animal
    public void update(Animal animal) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            animal.setLastModified(System.currentTimeMillis());
            animal.setSynced(false);
            animalDao.update(animal);
        });
    }
    
    // Delete animal
    public void delete(Animal animal) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            animalDao.delete(animal);
        });
    }
    
    // Get all animals
    public LiveData<List<Animal>> getAllAnimals() {
        return allAnimals;
    }
    
    // Get animal by ID
    public LiveData<Animal> getAnimalById(String animalId) {
        return animalDao.getAnimalById(animalId);
    }
    
    // Get animal by NFC tag
    public Animal getAnimalByNfcTag(String nfcTagId) {
        return animalDao.getAnimalByNfcTag(nfcTagId);
    }
    
    // Sync unsynced animals to cloud
    public void syncToCloud() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Animal> unsyncedAnimals = animalDao.getUnsyncedAnimals();
            for (Animal animal : unsyncedAnimals) {
                syncAnimalToFirestore(animal);
            }
        });
    }
    
    private void syncAnimalToFirestore(Animal animal) {
        firestore.collection("animals")
            .document(animal.getAnimalId())
            .set(animal)
            .addOnSuccessListener(aVoid -> {
                animalDao.markAsSynced(animal.getAnimalId());
            })
            .addOnFailureListener(e -> {
                // Log error, will retry later
            });
    }
}
```

### 7.2 Firebase Cloud Functions (Optional Enhancement)

```javascript
// Example Cloud Function for data validation
const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

exports.validateAnimalRegistration = functions.firestore
    .document('animals/{animalId}')
    .onCreate(async (snap, context) => {
        const data = snap.data();
        
        // Validate required fields
        if (!data.nfcTagId || !data.species || !data.ownerId) {
            await snap.ref.delete();
            throw new functions.https.HttpsError(
                'invalid-argument',
                'Missing required fields'
            );
        }
        
        // Check for duplicate NFC tags
        const existingAnimal = await admin.firestore()
            .collection('animals')
            .where('nfcTagId', '==', data.nfcTagId)
            .where('animalId', '!=', context.params.animalId)
            .get();
            
        if (!existingAnimal.empty) {
            await snap.ref.delete();
            throw new functions.https.HttpsError(
                'already-exists',
                'NFC tag already registered to another animal'
            );
        }
        
        return null;
    });
```

---

## 8. User Interface Design

### 8.1 UI/UX Principles

1. **Simplicity**: Minimal steps to complete tasks
2. **Offline-First**: Clear indication of offline/online status
3. **Touch-Friendly**: Large buttons (min 48dp x 48dp)
4. **Contrast**: High contrast for outdoor visibility
5. **Feedback**: Immediate visual feedback for all actions
6. **Error Handling**: Clear, actionable error messages

### 8.2 Key Screens

#### 8.2.1 Main Dashboard

```xml
<!-- activity_main.xml -->
<androidx.coordinatorlayout.widget.CoordinatorLayout>
    
    <!-- App Bar -->
    <com.google.android.material.appbar.AppBarLayout>
        <androidx.appcompat.widget.Toolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            android:background="?attr/colorPrimary"
            app:title="Livestock Manager"/>
    </com.google.android.material.appbar.AppBarLayout>
    
    <!-- Main Content -->
    <androidx.constraintlayout.widget.ConstraintLayout>
        
        <!-- Sync Status Indicator -->
        <LinearLayout
            android:id="@+id/syncStatusLayout"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:background="@color/sync_status_bg"
            android:padding="8dp">
            
            <ImageView
                android:id="@+id/syncIcon"
                android:layout_width="24dp"
                android:layout_height="24dp"
                android:src="@drawable/ic_cloud_off"/>
                
            <TextView
                android:id="@+id/syncStatusText"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Working Offline"
                android:textSize="14sp"/>
        </LinearLayout>
        
        <!-- Quick Action Cards -->
        <androidx.cardview.widget.CardView
            android:id="@+id/scanCard"
            android:layout_width="0dp"
            android:layout_height="120dp"
            android:layout_margin="16dp"
            app:cardElevation="4dp">
            
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:gravity="center"
                android:orientation="vertical">
                
                <ImageView
                    android:layout_width="48dp"
                    android:layout_height="48dp"
                    android:src="@drawable/ic_nfc"/>
                    
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Scan NFC Tag"
                    android:textSize="16sp"
                    android:textStyle="bold"/>
            </LinearLayout>
        </androidx.cardview.widget.CardView>
        
        <androidx.cardview.widget.CardView
            android:id="@+id/registerCard"
            android:layout_width="0dp"
            android:layout_height="120dp"
            android:layout_margin="16dp"
            app:cardElevation="4dp">
            
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="match_parent"
                android:gravity="center"
                android:orientation="vertical">
                
                <ImageView
                    android:layout_width="48dp"
                    android:layout_height="48dp"
                    android:src="@drawable/ic_add_animal"/>
                    
                <TextView
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="Register Animal"
                    android:textSize="16sp"
                    android:textStyle="bold"/>
            </LinearLayout>
        </androidx.cardview.widget.CardView>
        
        <!-- Animal List -->
        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/animalRecyclerView"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_margin="16dp"/>
            
    </androidx.constraintlayout.widget.ConstraintLayout>
    
    <!-- Floating Action Button -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fab"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="16dp"
        android:src="@drawable/ic_add"/>
        
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

#### 8.2.2 Animal Registration Screen

Key UI Components:
- Photo capture button with camera icon
- Text input fields for animal details
- Species spinner (dropdown)
- Gender radio buttons
- Date picker for birth date
- NFC tag write button (prominent)
- Save button

### 8.3 Color Scheme

```xml
<!-- colors.xml -->
<resources>
    <!-- Primary Colors -->
    <color name="colorPrimary">#2E7D32</color>          <!-- Green -->
    <color name="colorPrimaryDark">#1B5E20</color>
    <color name="colorAccent">#FF6F00</color>           <!-- Orange -->
    
    <!-- Status Colors -->
    <color name="colorSynced">#4CAF50</color>           <!-- Green -->
    <color name="colorUnsynced">#FFC107</color>         <!-- Amber -->
    <color name="colorError">#F44336</color>            <!-- Red -->
    
    <!-- Background Colors -->
    <color name="colorBackground">#FFFFFF</color>
    <color name="colorSurface">#F5F5F5</color>
    
    <!-- Text Colors -->
    <color name="textPrimary">#212121</color>
    <color name="textSecondary">#757575</color>
</resources>
```

---

## 9. Security Architecture

### 9.1 Security Principles

1. **Data Encryption**: All sensitive data encrypted at rest and in transit
2. **Authentication**: User authentication required for cloud sync
3. **Authorization**: Role-based access control
4. **Data Validation**: Input validation on all user inputs
5. **Secure Communication**: HTTPS/TLS for all network calls

### 9.2 Local Data Security

#### 9.2.1 Database Encryption

```java
// Using SQLCipher for database encryption
dependencies {
    implementation 'net.zetetic:android-database-sqlcipher:4.5.3'
}

// Database initialization with encryption
public static AppDatabase getInstance(Context context) {
    if (instance == null) {
        synchronized (AppDatabase.class) {
            if (instance == null) {
                SQLiteDatabase.loadLibs(context);
                
                SupportFactory factory = new SupportFactory(
                    SQLiteDatabase.getBytes("encryption_key".toCharArray())
                );
                
                instance = Room.databaseBuilder(
                    context.getApplicationContext(),
                    AppDatabase.class,
                    "livestock_database"
                )
                .openHelperFactory(factory)
                .build();
            }
        }
    }
    return instance;
}
```

#### 9.2.2 Secure Key Storage

```java
// Using Android KeyStore for encryption keys
public class SecureStorageManager {
    private static final String KEY_ALIAS = "LivestockAppKey";
    
    public void generateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            );
            
            KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build();
            
            keyGenerator.init(keyGenParameterSpec);
            keyGenerator.generateKey();
        }
    }
}
```

### 9.3 Firebase Security Rules

```javascript
// Firestore Security Rules
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // Animals collection
    match /animals/{animalId} {
      // Allow read if authenticated
      allow read: if request.auth != null;
      
      // Allow create if authenticated and owner matches auth user
      allow create: if request.auth != null &&
                      request.resource.data.ownerId == request.auth.uid;
      
      // Allow update if user is owner or admin
      allow update: if request.auth != null &&
                      (resource.data.ownerId == request.auth.uid ||
                       get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin');
      
      // Allow delete only for admins
      allow delete: if request.auth != null &&
                      get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin';
      
      // Health records sub-collection
      match /healthRecords/{recordId} {
        allow read: if request.auth != null;
        allow write: if request.auth != null &&
                       (get(/databases/$(database)/documents/animals/$(animalId)).data.ownerId == request.auth.uid ||
                        get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'vet');
      }
      
      // Movement records sub-collection
      match /movements/{movementId} {
        allow read: if request.auth != null;
        allow write: if request.auth != null &&
                       get(/databases/$(database)/documents/animals/$(animalId)).data.ownerId == request.auth.uid;
      }
    }
    
    // Users collection
    match /users/{userId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null && request.auth.uid == userId;
      allow update: if request.auth != null && request.auth.uid == userId;
      allow delete: if false; // Users cannot delete themselves
    }
  }
}

// Storage Security Rules
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /animal_photos/{animalId}/{imageId} {
      // Allow read if authenticated
      allow read: if request.auth != null;
      
      // Allow write if authenticated and file size < 5MB
      allow write: if request.auth != null &&
                     request.resource.size < 5 * 1024 * 1024 &&
                     request.resource.contentType.matches('image/.*');
    }
  }
}
```

### 9.4 Input Validation

```java
public class ValidationUtils {
    
    public static boolean isValidPhoneNumber(String phone) {
        // Zambian phone number format: +260XXXXXXXXX or 0XXXXXXXXX
        String pattern = "^(\\+260|0)[7-9]\\d{8}$";
        return phone != null && phone.matches(pattern);
    }
    
    public static boolean isValidDate(String date) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            Date parsedDate = sdf.parse(date);
            // Check if date is not in the future
            return parsedDate != null && !parsedDate.after(new Date());
        } catch (ParseException e) {
            return false;
        }
    }
    
    public static boolean isValidAnimalId(String animalId) {
        // UUID v4 format
        String pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$";
        return animalId != null && animalId.toLowerCase().matches(pattern);
    }
    
    public static String sanitizeInput(String input) {
        if (input == null) return "";
        // Remove potentially dangerous characters
        return input.replaceAll("[<>\"']", "").trim();
    }
}
```

---

## 10. Offline-First Architecture

### 10.1 Offline-First Principles

1. **Local-First**: All operations work on local database first
2. **Background Sync**: Sync happens in the background when online
3. **Conflict Resolution**: Last-write-wins with timestamps
4. **Queue Management**: Failed syncs are queued for retry
5. **User Awareness**: Clear indication of sync status

### 10.2 Sync Manager Implementation

```java
public class SyncManager {
    private final AnimalRepository animalRepository;
    private final HealthRecordRepository healthRecordRepository;
    private final MovementRepository movementRepository;
    private final ConnectivityManager connectivityManager;
    private final WorkManager workManager;
    
    public SyncManager(Context context) {
        this.animalRepository = new AnimalRepository((Application) context.getApplicationContext());
        this.healthRecordRepository = new HealthRecordRepository((Application) context.getApplicationContext());
        this.movementRepository = new MovementRepository((Application) context.getApplicationContext());
        this.connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        this.workManager = WorkManager.getInstance(context);
    }
    
    /**
     * Check if device is online
     */
    public boolean isOnline() {
        NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }
    
    /**
     * Start periodic sync
     */
    public void scheduleSyncWork() {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build();
        
        PeriodicWorkRequest syncWorkRequest = new PeriodicWorkRequest.Builder(
            SyncWorker.class,
            15, TimeUnit.MINUTES // Sync every 15 minutes when online
        )
        .setConstraints(constraints)
        .setBackoffCriteria(
            BackoffPolicy.EXPONENTIAL,
            WorkRequest.MIN_BACKOFF_MILLIS,
            TimeUnit.MILLISECONDS
        )
        .build();
        
        workManager.enqueueUniquePeriodicWork(
            "sync_work",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWorkRequest
        );
    }
    
    /**
     * Trigger immediate sync
     */
    public void syncNow() {
        if (!isOnline()) {
            // Queue for later
            return;
        }
        
        OneTimeWorkRequest syncWorkRequest = new OneTimeWorkRequest.Builder(SyncWorker.class)
            .build();
        
        workManager.enqueue(syncWorkRequest);
    }
}
```

### 10.3 Sync Worker

```java
public class SyncWorker extends Worker {
    
    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }
    
    @NonNull
    @Override
    public Result doWork() {
        try {
            syncAnimals();
            syncHealthRecords();
            syncMovementRecords();
            return Result.success();
        } catch (Exception e) {
            if (getRunAttemptCount() < 3) {
                return Result.retry();
            } else {
                return Result.failure();
            }
        }
    }
    
    private void syncAnimals() throws Exception {
        AnimalRepository repository = new AnimalRepository((Application) getApplicationContext());
        repository.syncToCloud();
    }
    
    private void syncHealthRecords() throws Exception {
        HealthRecordRepository repository = new HealthRecordRepository((Application) getApplicationContext());
        repository.syncToCloud();
    }
    
    private void syncMovementRecords() throws Exception {
        MovementRepository repository = new MovementRepository((Application) getApplicationContext());
        repository.syncToCloud();
    }
}
```

---

## 11. Data Synchronization

### 11.1 Sync Strategy

#### 11.1.1 Conflict Resolution

```java
public class ConflictResolver {
    
    /**
     * Resolve conflict between local and remote data
     * Strategy: Last-write-wins based on timestamp
     */
    public Animal resolveAnimalConflict(Animal local, Animal remote) {
        if (local.getLastModified() > remote.getLastModified()) {
            return local; // Local is newer
        } else {
            return remote; // Remote is newer
        }
    }
    
    /**
     * Merge strategy for specific fields
     */
    public Animal mergeAnimals(Animal local, Animal remote) {
        Animal merged = new Animal();
        
        // Always prefer non-null values
        merged.setAnimalId(local.getAnimalId());
        merged.setNfcTagId(local.getNfcTagId() != null ? local.getNfcTagId() : remote.getNfcTagId());
        merged.setLocalName(local.getLocalName() != null ? local.getLocalName() : remote.getLocalName());
        
        // Use timestamp for critical fields
        if (local.getLastModified() > remote.getLastModified()) {
            merged.setOwnerId(local.getOwnerId());
            merged.setOwnerName(local.getOwnerName());
            merged.setCurrentLocation(local.getCurrentLocation());
        } else {
            merged.setOwnerId(remote.getOwnerId());
            merged.setOwnerName(remote.getOwnerName());
            merged.setCurrentLocation(remote.getCurrentLocation());
        }
        
        merged.setLastModified(Math.max(local.getLastModified(), remote.getLastModified()));
        
        return merged;
    }
}
```

### 11.2 Sync Status Tracking

```java
public class SyncStatusTracker {
    private MutableLiveData<SyncStatus> syncStatus = new MutableLiveData<>();
    
    public enum SyncState {
        IDLE,
        SYNCING,
        SUCCESS,
        FAILED
    }
    
    public static class SyncStatus {
        private SyncState state;
        private int totalItems;
        private int syncedItems;
        private String errorMessage;
        private long lastSyncTime;
        
        // Constructors, getters, setters...
    }
    
    public void updateSyncStatus(SyncState state, int total, int synced) {
        SyncStatus status = new SyncStatus();
        status.setState(state);
        status.setTotalItems(total);
        status.setSyncedItems(synced);
        status.setLastSyncTime(System.currentTimeMillis());
        syncStatus.postValue(status);
    }
    
    public LiveData<SyncStatus> getSyncStatus() {
        return syncStatus;
    }
}
```

---

## 12. Testing Strategy

### 12.1 Unit Testing

#### 12.1.1 Database Tests

```java
@RunWith(AndroidJUnit4.class)
public class AnimalDaoTest {
    private AppDatabase database;
    private AnimalDao animalDao;
    
    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        animalDao = database.animalDao();
    }
    
    @After
    public void closeDb() {
        database.close();
    }
    
    @Test
    public void insertAndRetrieveAnimal() throws Exception {
        Animal animal = new Animal();
        animal.setAnimalId("test-id-123");
        animal.setNfcTagId("nfc-tag-456");
        animal.setSpecies("cattle");
        animal.setRegistrationDate("2026-02-16");
        
        animalDao.insert(animal);
        
        Animal retrieved = animalDao.getAnimalByNfcTag("nfc-tag-456");
        
        assertEquals("test-id-123", retrieved.getAnimalId());
        assertEquals("cattle", retrieved.getSpecies());
    }
    
    @Test
    public void testUnsyncedAnimalsQuery() {
        Animal animal1 = createTestAnimal("id1", false);
        Animal animal2 = createTestAnimal("id2", true);
        Animal animal3 = createTestAnimal("id3", false);
        
        animalDao.insert(animal1);
        animalDao.insert(animal2);
        animalDao.insert(animal3);
        
        List<Animal> unsynced = animalDao.getUnsyncedAnimals();
        
        assertEquals(2, unsynced.size());
    }
}
```

#### 12.1.2 NFC Manager Tests

```java
@RunWith(AndroidJUnit4.class)
public class NFCManagerTest {
    private NFCManager nfcManager;
    private Context context;
    
    @Before
    public void setup() {
        context = ApplicationProvider.getApplicationContext();
        nfcManager = new NFCManager(context);
    }
    
    @Test
    public void testFormatNFCPayload() {
        NFCTagData data = new NFCTagData();
        data.setAnimalId("test-animal-id-123456789012345");
        data.setRegistrationDate("20260216");
        data.setOwnerName("John Doe");
        data.setOwnerContact("260977123456");
        
        String payload = nfcManager.formatNFCPayload(data);
        
        assertEquals(144, payload.length());
        assertTrue(payload.startsWith("test-animal-id-123456789012345"));
    }
    
    @Test
    public void testParseNFCPayload() {
        String payload = String.format("%-36s%-8s%-36s%-12s", 
            "test-id", "20260216", "John Doe", "260977123456");
        
        NFCTagData data = nfcManager.parseNFCPayload(payload);
        
        assertEquals("test-id", data.getAnimalId().trim());
        assertEquals("20260216", data.getRegistrationDate());
    }
}
```

### 12.2 Integration Testing

```java
@RunWith(AndroidJUnit4.class)
public class AnimalRepositoryTest {
    private AnimalRepository repository;
    
    @Before
    public void setup() {
        Context context = ApplicationProvider.getApplicationContext();
        repository = new AnimalRepository((Application) context);
    }
    
    @Test
    public void testInsertAndRetrieve() throws Exception {
        Animal animal = createTestAnimal();
        repository.insert(animal);
        
        // Wait for background operation
        Thread.sleep(100);
        
        LiveData<Animal> liveAnimal = repository.getAnimalById(animal.getAnimalId());
        Animal retrieved = LiveDataTestUtil.getValue(liveAnimal);
        
        assertNotNull(retrieved);
        assertEquals(animal.getAnimalId(), retrieved.getAnimalId());
    }
}
```

### 12.3 UI Testing (Espresso)

```java
@RunWith(AndroidJUnit4.class)
@LargeTest
public class MainActivityTest {
    
    @Rule
    public ActivityScenarioRule<MainActivity> activityRule = 
        new ActivityScenarioRule<>(MainActivity.class);
    
    @Test
    public void testNavigationToRegistration() {
        // Click register card
        onView(withId(R.id.registerCard)).perform(click());
        
        // Verify registration activity opened
        onView(withId(R.id.registrationForm)).check(matches(isDisplayed()));
    }
    
    @Test
    public void testAnimalListDisplay() {
        // Verify RecyclerView is displayed
        onView(withId(R.id.animalRecyclerView)).check(matches(isDisplayed()));
        
        // Verify at least one item (if database has data)
        onView(withId(R.id.animalRecyclerView))
            .check(matches(hasMinimumChildCount(0)));
    }
}
```

### 12.4 NFC Testing Protocol

#### Manual NFC Testing Checklist:

1. **Read Operations**:
   - [ ] Read blank NFC tag successfully
   - [ ] Read previously written tag
   - [ ] Handle read errors gracefully
   - [ ] Test read distance (5cm, 10cm)
   - [ ] Test with phone in different orientations

2. **Write Operations**:
   - [ ] Write to blank tag successfully
   - [ ] Overwrite existing tag
   - [ ] Handle write-protected tags
   - [ ] Verify data integrity after write
   - [ ] Test multiple consecutive writes

3. **Environmental Conditions**:
   - [ ] Test in direct sunlight
   - [ ] Test with wet tags
   - [ ] Test with dirty tags
   - [ ] Test tag on animal (if possible)
   - [ ] Test in dusty conditions

4. **Performance**:
   - [ ] Measure read time (target: <500ms)
   - [ ] Measure write time (target: <1000ms)
   - [ ] Test with low battery
   - [ ] Test with multiple apps using NFC

---

## 13. Deployment Architecture

### 13.1 Development Environment

```
Developer Workstation
    ├── Android Studio (Latest)
    ├── JDK 8 or 11
    ├── Android SDK (API 24+)
    ├── Git
    └── Firebase CLI (optional)

Testing Devices
    ├── Physical Android device (NFC-enabled)
    ├── Android Emulator (for non-NFC testing)
    └── Various Android versions (7.0 to 13)

Version Control
    └── GitHub Repository
        ├── Main branch (production)
        ├── Develop branch (integration)
        └── Feature branches
```

### 13.2 Build Configuration

```gradle
// app/build.gradle
android {
    compileSdk 33
    
    defaultConfig {
        applicationId "com.unilus.livestocktraceability"
        minSdk 24
        targetSdk 33
        versionCode 1
        versionName "1.0.0"
        
        testInstrumentationRunner "androidx.test.runner.AndroidJUnitRunner"
    }
    
    buildTypes {
        debug {
            debuggable true
            applicationIdSuffix ".debug"
            versionNameSuffix "-DEBUG"
            
            buildConfigField "String", "BASE_URL", '"https://dev-api.example.com"'
            buildConfigField "boolean", "ENABLE_LOGGING", "true"
        }
        
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
            
            buildConfigField "String", "BASE_URL", '"https://api.example.com"'
            buildConfigField "boolean", "ENABLE_LOGGING", "false"
        }
    }
    
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_1_8
        targetCompatibility JavaVersion.VERSION_1_8
    }
    
    buildFeatures {
        viewBinding true
    }
}

dependencies {
    // AndroidX Core
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.9.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
    
    // Architecture Components
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.6.1'
    implementation 'androidx.lifecycle:lifecycle-livedata:2.6.1'
    
    // Room Database
    def room_version = "2.5.2"
    implementation "androidx.room:room-runtime:$room_version"
    annotationProcessor "androidx.room:room-compiler:$room_version"
    
    // Firebase
    implementation platform('com.google.firebase:firebase-bom:32.2.2')
    implementation 'com.google.firebase:firebase-firestore'
    implementation 'com.google.firebase:firebase-storage'
    implementation 'com.google.firebase:firebase-auth'
    
    // WorkManager for background sync
    implementation 'androidx.work:work-runtime:2.8.1'
    
    // Image Loading
    implementation 'com.github.bumptech.glide:glide:4.15.1'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.15.1'
    
    // Testing
    testImplementation 'junit:junit:4.13.2'
    androidTestImplementation 'androidx.test.ext:junit:1.1.5'
    androidTestImplementation 'androidx.test.espresso:espresso-core:3.5.1'
    androidTestImplementation 'androidx.room:room-testing:2.5.2'
}
```

### 13.3 Deployment Process

#### 13.3.1 Development Build

```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Run tests
./gradlew test
./gradlew connectedAndroidTest
```

#### 13.3.2 Release Build

```bash
# Build release APK
./gradlew assembleRelease

# Build Android App Bundle for Play Store
./gradlew bundleRelease
```

#### 13.3.3 Signing Configuration

```gradle
android {
    signingConfigs {
        release {
            storeFile file("keystore/release.keystore")
            storePassword System.getenv("KEYSTORE_PASSWORD")
            keyAlias System.getenv("KEY_ALIAS")
            keyPassword System.getenv("KEY_PASSWORD")
        }
    }
    
    buildTypes {
        release {
            signingConfig signingConfigs.release
            // ... other configurations
        }
    }
}
```

---

## 14. Development Guidelines

### 14.1 Code Style

#### 14.1.1 Naming Conventions

```java
// Classes: PascalCase
public class AnimalRepository { }

// Methods: camelCase
public void insertAnimal(Animal animal) { }

// Variables: camelCase
private String animalId;

// Constants: UPPER_SNAKE_CASE
private static final String TAG = "AnimalRepository";
private static final int MAX_RETRY_COUNT = 3;

// Layout files: lowercase_with_underscores
// activity_main.xml
// fragment_animal_detail.xml
// item_animal_list.xml

// Resource IDs: camelCase with type prefix
// @+id/textViewAnimalName
// @+id/buttonSaveAnimal
```

#### 14.1.2 Package Structure

```
com.unilus.livestocktraceability
    ├── data
    │   ├── local
    │   │   ├── dao
    │   │   ├── entity
    │   │   └── database
    │   ├── remote
    │   │   └── firebase
    │   ├── repository
    │   └── model
    ├── ui
    │   ├── main
    │   ├── registration
    │   ├── detail
    │   ├── health
    │   └── adapters
    ├── utils
    │   ├── nfc
    │   ├── sync
    │   └── validation
    └── viewmodel
```

### 14.2 Documentation Standards

```java
/**
 * Repository class for managing Animal data operations.
 * Implements offline-first pattern with cloud synchronization.
 * 
 * @author Chingwala Musukwa
 * @version 1.0
 * @since 2026-02-16
 */
public class AnimalRepository {
    
    /**
     * Inserts a new animal into the local database.
     * The animal will be queued for cloud synchronization.
     * 
     * @param animal The animal entity to insert
     * @throws IllegalArgumentException if animal is null or invalid
     */
    public void insert(Animal animal) {
        if (animal == null || !ValidationUtils.isValidAnimalId(animal.getAnimalId())) {
            throw new IllegalArgumentException("Invalid animal data");
        }
        
        // Implementation...
    }
}
```

### 14.3 Error Handling

```java
public class ErrorHandler {
    
    /**
     * Handle database errors
     */
    public static void handleDatabaseError(Exception e, Context context) {
        Log.e(TAG, "Database error: " + e.getMessage(), e);
        
        if (e instanceof SQLiteException) {
            Toast.makeText(context, 
                "Database error. Please try again.", 
                Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, 
                "An unexpected error occurred.", 
                Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Handle NFC errors
     */
    public static void handleNFCError(Exception e, Context context) {
        Log.e(TAG, "NFC error: " + e.getMessage(), e);
        
        String message;
        if (e instanceof TagLostException) {
            message = "NFC tag moved away. Please hold steady.";
        } else if (e instanceof FormatException) {
            message = "Invalid tag format. Please use a compatible NFC tag.";
        } else {
            message = "Error reading NFC tag. Please try again.";
        }
        
        Toast.makeText(context, message, Toast.LENGTH_LONG).show();
    }
    
    /**
     * Handle network errors
     */
    public static void handleNetworkError(Exception e, Context context) {
        Log.e(TAG, "Network error: " + e.getMessage(), e);
        
        if (e instanceof UnknownHostException || e instanceof ConnectException) {
            Toast.makeText(context, 
                "No internet connection. Working offline.", 
                Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, 
                "Network error. Data will sync when online.", 
                Toast.LENGTH_SHORT).show();
        }
    }
}
```

---

## 15. Performance Requirements

### 15.1 Performance Targets

| Metric | Target | Critical Threshold |
|--------|--------|-------------------|
| App Launch Time | < 2 seconds | < 3 seconds |
| NFC Tag Read Time | < 500ms | < 1 second |
| NFC Tag Write Time | < 1000ms | < 2 seconds |
| Database Query Time | < 100ms | < 300ms |
| Image Load Time | < 1 second | < 2 seconds |
| Sync Time (per animal) | < 2 seconds | < 5 seconds |
| Battery Usage (active) | < 5% per hour | < 10% per hour |
| Memory Usage | < 150MB | < 250MB |
| APK Size | < 15MB | < 25MB |

### 15.2 Performance Optimization Strategies

#### 15.2.1 Database Optimization

```java
// Use indices for frequent queries
@Entity(tableName = "animals",
        indices = {
            @Index(value = "nfcTagId", unique = true),
            @Index("ownerId"),
            @Index("isSynced")
        })
public class Animal { ... }

// Use pagination for large lists
@Query("SELECT * FROM animals ORDER BY registrationDate DESC LIMIT :limit OFFSET :offset")
List<Animal> getAnimalsPaginated(int limit, int offset);

// Use background threads for database operations
AppDatabase.databaseWriteExecutor.execute(() -> {
    // Database operation
});
```

#### 15.2.2 Image Optimization

```java
// Compress images before storage
public Bitmap compressImage(Bitmap original, int maxWidth, int maxHeight) {
    int width = original.getWidth();
    int height = original.getHeight();
    
    float scaleFactor = Math.min(
        (float) maxWidth / width,
        (float) maxHeight / height
    );
    
    if (scaleFactor < 1.0f) {
        int newWidth = Math.round(width * scaleFactor);
        int newHeight = Math.round(height * scaleFactor);
        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
    
    return original;
}

// Use Glide for efficient image loading
Glide.with(context)
    .load(imagePath)
    .placeholder(R.drawable.placeholder)
    .error(R.drawable.error_image)
    .diskCacheStrategy(DiskCacheStrategy.ALL)
    .into(imageView);
```

#### 15.2.3 Battery Optimization

```java
// Use JobScheduler for background tasks
public void scheduleBackgroundSync() {
    JobScheduler jobScheduler = (JobScheduler) getSystemService(Context.JOB_SCHEDULER_SERVICE);
    
    JobInfo jobInfo = new JobInfo.Builder(SYNC_JOB_ID, 
        new ComponentName(this, SyncJobService.class))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setRequiresBatteryNotLow(true)
        .setPeriodic(15 * 60 * 1000) // 15 minutes
        .build();
    
    jobScheduler.schedule(jobInfo);
}
```

---

## 16. Appendices

### Appendix A: Glossary

| Term | Definition |
|------|------------|
| **NFC** | Near Field Communication - short-range wireless technology |
| **NTAG213** | Specific type of NFC tag with 144 bytes user memory |
| **DAO** | Data Access Object - interface for database operations |
| **MVVM** | Model-View-ViewModel architectural pattern |
| **Room** | Android's SQLite object mapping library |
| **Firestore** | Google's NoSQL cloud database |
| **LiveData** | Android lifecycle-aware observable data holder |
| **UUID** | Universally Unique Identifier |

### Appendix B: References

1. Android Developers Documentation: https://developer.android.com
2. Firebase Documentation: https://firebase.google.com/docs
3. NFC Forum Specifications: https://nfc-forum.org
4. ISO/IEC 14443 Standard
5. Material Design Guidelines: https://material.io

### Appendix C: Change Log

| Version | Date | Changes | Author |
|---------|------|---------|--------|
| 1.0 | 2026-02-16 | Initial document creation | Chingwala Musukwa |

---

## Document Approval

| Role | Name | Signature | Date |
|------|------|-----------|------|
| Developer | Chingwala Musukwa | | |
| Supervisor | Mr. Paul Sikalinda | | |
| Technical Reviewer | [TBD] | | |

---

**End of Technical Software Document**
