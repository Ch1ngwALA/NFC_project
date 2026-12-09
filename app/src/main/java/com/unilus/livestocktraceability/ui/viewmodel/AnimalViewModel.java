package com.unilus.livestocktraceability.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.data.repository.AnimalRepository;

import java.util.List;

public class AnimalViewModel extends AndroidViewModel {
    private final AnimalRepository repository;
    private final LiveData<List<Animal>> allAnimals;

    public AnimalViewModel(@NonNull Application application) {
        super(application);
        repository = new AnimalRepository(application);
        allAnimals = repository.getAllAnimals();
    }

    public LiveData<List<Animal>> getAllAnimals() {
        return allAnimals;
    }

    public LiveData<Animal> getAnimalById(String animalId) {
        return repository.getAnimalById(animalId);
    }

    public void insert(Animal animal) {
        repository.insert(animal);
    }

    public void update(Animal animal) {
        repository.update(animal);
    }

    public void delete(Animal animal) {
        repository.delete(animal);
    }

    public void insert(Animal animal, Runnable onDone) {
        repository.insert(animal, onDone);
    }

    public LiveData<Integer> countAll() {
        return repository.countAll();
    }

    public void lookup(String animalId, String nfcTagId, java.util.function.Consumer<Animal> callback) {
        repository.lookup(animalId, nfcTagId, callback);
    }

    public void linkNfcTag(String animalId, String tagUid, java.util.function.Consumer<Boolean> callback) {
        repository.linkNfcTag(animalId, tagUid, callback);
    }

    public void applyMovement(String animalId, com.unilus.livestocktraceability.data.local.entity.MovementRecord m) {
        repository.applyMovement(animalId, m);
    }
}
