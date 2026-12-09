package com.unilus.livestocktraceability.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.dao.MovementRecordDao;
import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;
import com.unilus.livestocktraceability.utils.sync.SyncManager;

import java.util.List;
import java.util.concurrent.ExecutorService;

public class MovementRepository {
    private final Application application;
    private final MovementRecordDao movementRecordDao;
    private final ExecutorService executor = AppDatabase.databaseWriteExecutor;

    public MovementRepository(Application application) {
        this.application = application;
        movementRecordDao = AppDatabase.getInstance(application).movementRecordDao();
    }

    public void insert(MovementRecord record) {
        executor.execute(() -> {
            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);
            movementRecordDao.insert(record);
            SyncManager.requestSync(application);
        });
    }

    public void update(MovementRecord record) {
        executor.execute(() -> {
            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);
            movementRecordDao.update(record);
            SyncManager.requestSync(application);
        });
    }

    public void delete(MovementRecord record) {
        executor.execute(() -> movementRecordDao.delete(record));
    }

    public LiveData<List<MovementRecord>> getMovementsByAnimal(String animalId) {
        return movementRecordDao.getMovementsByAnimal(animalId);
    }

    public LiveData<Integer> countForAnimal(String animalId) {
        return movementRecordDao.countForAnimal(animalId);
    }
}
