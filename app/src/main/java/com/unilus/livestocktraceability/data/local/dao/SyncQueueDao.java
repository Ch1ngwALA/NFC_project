package com.unilus.livestocktraceability.data.local.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.unilus.livestocktraceability.data.local.entity.SyncQueueItem;

import java.util.List;

@Dao
public interface SyncQueueDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SyncQueueItem item);

    @Update
    void update(SyncQueueItem item);

    @Delete
    void delete(SyncQueueItem item);

    @Query("SELECT * FROM sync_queue ORDER BY timestamp ASC")
    List<SyncQueueItem> getAllQueueItems();

    @Query("SELECT * FROM sync_queue WHERE id = :id")
    SyncQueueItem getQueueItemById(int id);
}
