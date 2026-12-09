package com.unilus.livestocktraceability;

import android.app.Application;

import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.utils.security.AppLock;
import com.unilus.livestocktraceability.utils.sync.SyncManager;

public class LivestockApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Require device biometric / PIN before any screen is usable
        AppLock.install(this);

        // Initialise the encrypted local database
        AppDatabase.getInstance(this);

        // Periodic background sync (every 15 min when online and signed in)
        new SyncManager(this).scheduleSyncWork();
    }
}
