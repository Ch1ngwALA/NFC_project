package com.unilus.livestocktraceability.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.unilus.livestocktraceability.data.local.entity.HealthRecord;

import java.util.List;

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

    @Query("SELECT * FROM health_records WHERE recordId = :recordId")
    HealthRecord getRecordByIdSync(String recordId);

    @Query("SELECT COUNT(*) FROM health_records WHERE isSynced = 0")
    LiveData<Integer> countUnsynced();

    @Query("SELECT COUNT(*) FROM health_records WHERE animalId = :animalId")
    LiveData<Integer> countForAnimal(String animalId);
}
