package com.unilus.livestocktraceability.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.dao.HealthRecordDao;
import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.data.local.entity.HealthRecord;
import com.unilus.livestocktraceability.utils.sync.SyncManager;

import java.util.List;
import java.util.concurrent.ExecutorService;

public class HealthRecordRepository {
    private final Application application;
    private final HealthRecordDao healthRecordDao;
    private final ExecutorService executor = AppDatabase.databaseWriteExecutor;

    public HealthRecordRepository(Application application) {
        this.application = application;
        healthRecordDao = AppDatabase.getInstance(application).healthRecordDao();
    }

    public void insert(HealthRecord record) {
        executor.execute(() -> {
            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);
            healthRecordDao.insert(record);
            SyncManager.requestSync(application);
        });
    }

    public void update(HealthRecord record) {
        executor.execute(() -> {
            record.setLastModified(System.currentTimeMillis());
            record.setSynced(false);
            healthRecordDao.update(record);
            SyncManager.requestSync(application);
        });
    }

    public void delete(HealthRecord record) {
        executor.execute(() -> healthRecordDao.delete(record));
    }

    public LiveData<List<HealthRecord>> getRecordsByAnimal(String animalId) {
        return healthRecordDao.getRecordsByAnimal(animalId);
    }

    public LiveData<List<HealthRecord>> getRecordsByType(String type) {
        return healthRecordDao.getRecordsByType(type);
    }

    public LiveData<Integer> countForAnimal(String animalId) {
        return healthRecordDao.countForAnimal(animalId);
    }
}
