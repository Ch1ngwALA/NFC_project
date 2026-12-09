package com.unilus.livestocktraceability.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.unilus.livestocktraceability.data.local.entity.Animal;

import java.util.List;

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

    @Query("SELECT * FROM animals WHERE animalId = :animalId")
    Animal getAnimalByIdSync(String animalId);

    @Query("SELECT COUNT(*) FROM animals")
    LiveData<Integer> countAll();

    @Query("SELECT COUNT(*) FROM animals WHERE isSynced = 0")
    LiveData<Integer> countUnsynced();

    @Query("UPDATE animals SET ownerId = :ownerId WHERE animalId = :animalId")
    void setOwner(String animalId, String ownerId);

    @Query("UPDATE animals SET nfcTagId = :tagId, isSynced = 0, lastModified = :now WHERE animalId = :animalId")
    int setNfcTag(String animalId, String tagId, long now);
}
