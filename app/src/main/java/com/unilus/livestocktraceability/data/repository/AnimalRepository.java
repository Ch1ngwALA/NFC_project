package com.unilus.livestocktraceability.data.repository;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.unilus.livestocktraceability.data.local.dao.AnimalDao;
import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;
import com.unilus.livestocktraceability.utils.sync.SyncManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

/**
 * Local-first repository: every write goes to Room immediately and is flagged
 * as unsynced; {@link com.unilus.livestocktraceability.utils.sync.SyncEngine}
 * pushes it to Firestore in the background.
 */
public class AnimalRepository {
    private final Application application;
    private final AnimalDao animalDao;
    private final LiveData<List<Animal>> allAnimals;
    private final ExecutorService executor = AppDatabase.databaseWriteExecutor;
    private final Handler main = new Handler(Looper.getMainLooper());

    public AnimalRepository(Application application) {
        this.application = application;
        animalDao = AppDatabase.getInstance(application).animalDao();
        allAnimals = animalDao.getAllAnimals();
    }

    /** Insert, or update in place if the animal already exists (avoids REPLACE cascading deletes). */
    public void insert(Animal animal) {
        insert(animal, null);
    }

    public void insert(Animal animal, Runnable onDone) {
        executor.execute(() -> {
            animal.setLastModified(System.currentTimeMillis());
            animal.setSynced(false);
            if (animalDao.getAnimalByIdSync(animal.getAnimalId()) != null) {
                animalDao.update(animal);
            } else {
                animalDao.insert(animal);
            }
            SyncManager.requestSync(application);
            if (onDone != null) {
                main.post(onDone);
            }
        });
    }

    public void update(Animal animal) {
        executor.execute(() -> {
            animal.setLastModified(System.currentTimeMillis());
            animal.setSynced(false);
            animalDao.update(animal);
            SyncManager.requestSync(application);
        });
    }

    public void delete(Animal animal) {
        executor.execute(() -> animalDao.delete(animal));
    }

    public LiveData<List<Animal>> getAllAnimals() {
        return allAnimals;
    }

    public LiveData<Animal> getAnimalById(String animalId) {
        return animalDao.getAnimalById(animalId);
    }

    public LiveData<Integer> countAll() {
        return animalDao.countAll();
    }

    /** Looks an animal up by its stored ID first, then by NFC tag UID. Result is delivered on the main thread. */
    public void lookup(String animalId, String nfcTagId, Consumer<Animal> callback) {
        executor.execute(() -> {
            Animal found = null;
            if (animalId != null && !animalId.isEmpty()) {
                found = animalDao.getAnimalByIdSync(animalId);
            }
            if (found == null && nfcTagId != null && !nfcTagId.isEmpty()) {
                found = animalDao.getAnimalByNfcTag(nfcTagId);
            }
            final Animal result = found;
            main.post(() -> callback.accept(result));
        });
    }

    /**
     * Links a physical tag (by UID) to an animal. Reports false if the tag is
     * already linked to a different animal.
     */
    public void linkNfcTag(String animalId, String tagUid, Consumer<Boolean> callback) {
        executor.execute(() -> {
            boolean ok;
            Animal other = animalDao.getAnimalByNfcTag(tagUid);
            if (other != null && !other.getAnimalId().equals(animalId)) {
                ok = false;
            } else {
                ok = animalDao.setNfcTag(animalId, tagUid, System.currentTimeMillis()) > 0;
                if (ok) {
                    SyncManager.requestSync(application);
                }
            }
            final boolean result = ok;
            main.post(() -> callback.accept(result));
        });
    }

    /** Transfers and sales change who holds the animal; the history lives in MovementRecord. */
    public void applyMovement(String animalId, MovementRecord m) {
        executor.execute(() -> {
            Animal a = animalDao.getAnimalByIdSync(animalId);
            if (a == null) {
                return;
            }
            String type = m.getMovementType() != null ? m.getMovementType() : "";
            boolean changesHolder = (type.equals("transfer") || type.equals("sale"))
                    && m.getToOwnerName() != null && !m.getToOwnerName().isEmpty();
            if (changesHolder) {
                a.setOwnerName(m.getToOwnerName());
                a.setOwnerContact(m.getToOwnerContact());
            }
            if (m.getToLocation() != null && !m.getToLocation().isEmpty()) {
                a.setCurrentLocation(m.getToLocation());
            }
            a.setLastModified(System.currentTimeMillis());
            a.setSynced(false);
            animalDao.update(a);
            SyncManager.requestSync(application);
        });
    }
}
