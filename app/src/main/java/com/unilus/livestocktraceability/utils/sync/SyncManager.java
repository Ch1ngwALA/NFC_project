package com.unilus.livestocktraceability.utils.sync;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import com.unilus.livestocktraceability.utils.auth.AccountManager;

import java.util.concurrent.TimeUnit;

public class SyncManager {
    private static final String PREFS = "sync_prefs";
    private static final String KEY_LAST_SYNC = "last_sync";
    private static final String PERIODIC_NAME = "sync_work";
    private static final String ONE_TIME_NAME = "sync_now";

    private final Context context;
    private final ConnectivityManager connectivityManager;
    private final WorkManager workManager;

    public SyncManager(Context context) {
        this.context = context.getApplicationContext();
        this.connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        this.workManager = WorkManager.getInstance(context);
    }

    public boolean isOnline() {
        Network network = connectivityManager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private static Constraints connected() {
        return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
    }

    /** Periodic background sync (every 15 min while online). */
    public void scheduleSyncWork() {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(SyncWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(connected())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build();
        workManager.enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /**
     * Ask for a sync as soon as the device is online. No-op when the user is not
     * signed in, so purely local use never touches the network.
     */
    public static void requestSync(Context context) {
        if (!AccountManager.isSignedIn()) {
            return;
        }
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(connected())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(ONE_TIME_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
    }

    /** User-initiated sync. Returns false (and does nothing) when it cannot run. */
    public boolean syncNow() {
        if (!AccountManager.isSignedIn() || !isOnline()) {
            return false;
        }
        requestSync(context);
        return true;
    }

    public static void saveLastSync(Context context, long time) {
        prefs(context).edit().putLong(KEY_LAST_SYNC, time).apply();
    }

    public static long getLastSync(Context context) {
        return prefs(context).getLong(KEY_LAST_SYNC, 0L);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
