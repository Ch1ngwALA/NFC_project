package com.unilus.livestocktraceability.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.unilus.livestocktraceability.data.local.entity.MovementRecord;

import java.util.List;

@Dao
public interface MovementRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(MovementRecord record);

    @Update
    void update(MovementRecord record);

    @Delete
    void delete(MovementRecord record);

    @Query("SELECT * FROM movement_records WHERE animalId = :animalId ORDER BY movementDate DESC")
    LiveData<List<MovementRecord>> getMovementsByAnimal(String animalId);

    @Query("SELECT * FROM movement_records WHERE isSynced = 0")
    List<MovementRecord> getUnsyncedMovements();

    @Query("UPDATE movement_records SET isSynced = 1 WHERE movementId = :movementId")
    void markAsSynced(String movementId);

    @Query("SELECT * FROM movement_records WHERE movementId = :movementId")
    MovementRecord getMovementByIdSync(String movementId);

    @Query("SELECT COUNT(*) FROM movement_records WHERE isSynced = 0")
    LiveData<Integer> countUnsynced();

    @Query("SELECT COUNT(*) FROM movement_records WHERE animalId = :animalId")
    LiveData<Integer> countForAnimal(String animalId);
}
