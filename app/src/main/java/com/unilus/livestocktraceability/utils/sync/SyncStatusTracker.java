package com.unilus.livestocktraceability.utils.sync;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class SyncStatusTracker {
    private static MutableLiveData<SyncStatus> syncStatus = new MutableLiveData<>();

    public enum SyncState {
        IDLE,
        SIGNED_OUT,
        SYNCING,
        SUCCESS,
        FAILED
    }

    public static class SyncStatus {
        private SyncState state;
        private int totalItems;
        private int syncedItems;
        private String errorMessage;
        private long lastSyncTime;

        public SyncState getState() {
            return state;
        }

        public void setState(SyncState state) {
            this.state = state;
        }

        public int getTotalItems() {
            return totalItems;
        }

        public void setTotalItems(int totalItems) {
            this.totalItems = totalItems;
        }

        public int getSyncedItems() {
            return syncedItems;
        }

        public void setSyncedItems(int syncedItems) {
            this.syncedItems = syncedItems;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public long getLastSyncTime() {
            return lastSyncTime;
        }

        public void setLastSyncTime(long lastSyncTime) {
            this.lastSyncTime = lastSyncTime;
        }
    }

    public static void update(SyncState state, int items, String error) {
        SyncStatus status = new SyncStatus();
        status.setState(state);
        status.setTotalItems(items);
        status.setSyncedItems(items);
        status.setErrorMessage(error);
        status.setLastSyncTime(System.currentTimeMillis());
        syncStatus.postValue(status);
    }

    public static LiveData<SyncStatus> getSyncStatus() {
        return syncStatus;
    }
}
