package com.unilus.livestocktraceability.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.entity.HealthRecord;
import com.unilus.livestocktraceability.data.repository.HealthRecordRepository;

import java.util.List;

public class HealthRecordViewModel extends AndroidViewModel {
    private final HealthRecordRepository repository;

    public HealthRecordViewModel(@NonNull Application application) {
        super(application);
        repository = new HealthRecordRepository(application);
    }

    public LiveData<List<HealthRecord>> getRecordsByAnimal(String animalId) {
        return repository.getRecordsByAnimal(animalId);
    }

    public LiveData<List<HealthRecord>> getRecordsByType(String type) {
        return repository.getRecordsByType(type);
    }

    public void insert(HealthRecord record) {
        repository.insert(record);
    }

    public void update(HealthRecord record) {
        repository.update(record);
    }

    public void delete(HealthRecord record) {
        repository.delete(record);
    }

    public LiveData<Integer> countForAnimal(String animalId) {
        return repository.countForAnimal(animalId);
    }
}
