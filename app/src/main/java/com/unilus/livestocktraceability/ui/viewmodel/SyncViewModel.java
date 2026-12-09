package com.unilus.livestocktraceability.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.utils.sync.SyncManager;
import com.unilus.livestocktraceability.utils.sync.SyncStatusTracker;

public class SyncViewModel extends AndroidViewModel {
    private final SyncManager syncManager;
    private final LiveData<SyncStatusTracker.SyncStatus> syncStatus;
    private final MediatorLiveData<Integer> pending = new MediatorLiveData<>();
    private int pendingAnimals, pendingHealth, pendingMovements;

    public SyncViewModel(@NonNull Application application) {
        super(application);
        syncManager = new SyncManager(application);
        syncStatus = SyncStatusTracker.getSyncStatus();

        AppDatabase db = AppDatabase.getInstance(application);
        pending.addSource(db.animalDao().countUnsynced(), n -> {
            pendingAnimals = n != null ? n : 0;
            publish();
        });
        pending.addSource(db.healthRecordDao().countUnsynced(), n -> {
            pendingHealth = n != null ? n : 0;
            publish();
        });
        pending.addSource(db.movementRecordDao().countUnsynced(), n -> {
            pendingMovements = n != null ? n : 0;
            publish();
        });
    }

    private void publish() {
        pending.setValue(pendingAnimals + pendingHealth + pendingMovements);
    }

    public LiveData<SyncStatusTracker.SyncStatus> getSyncStatus() {
        return syncStatus;
    }

    /** Number of local records (animals + health + movements) not yet in the cloud. */
    public LiveData<Integer> getPendingCount() {
        return pending;
    }

    public boolean syncNow() {
        return syncManager.syncNow();
    }

    public boolean isOnline() {
        return syncManager.isOnline();
    }

    public void scheduleSync() {
        syncManager.scheduleSyncWork();
    }
}
