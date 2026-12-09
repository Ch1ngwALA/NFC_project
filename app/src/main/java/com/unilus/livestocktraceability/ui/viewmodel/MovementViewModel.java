package com.unilus.livestocktraceability.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.entity.MovementRecord;
import com.unilus.livestocktraceability.data.repository.MovementRepository;

import java.util.List;

public class MovementViewModel extends AndroidViewModel {
    private final MovementRepository repository;

    public MovementViewModel(@NonNull Application application) {
        super(application);
        repository = new MovementRepository(application);
    }

    public LiveData<List<MovementRecord>> getMovementsByAnimal(String animalId) {
        return repository.getMovementsByAnimal(animalId);
    }

    public void insert(MovementRecord record) {
        repository.insert(record);
    }

    public void update(MovementRecord record) {
        repository.update(record);
    }

    public void delete(MovementRecord record) {
        repository.delete(record);
    }

    public LiveData<Integer> countForAnimal(String animalId) {
        return repository.countForAnimal(animalId);
    }
}
