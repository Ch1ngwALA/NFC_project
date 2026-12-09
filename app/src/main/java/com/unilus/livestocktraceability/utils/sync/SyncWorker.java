package com.unilus.livestocktraceability.utils.sync;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.unilus.livestocktraceability.utils.auth.AccountManager;

public class SyncWorker extends Worker {
    private static final int MAX_ATTEMPTS = 3;

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        String uid = AccountManager.uid();
        if (uid == null) {
            // Nothing to do until the user signs in; local data is untouched.
            SyncStatusTracker.update(SyncStatusTracker.SyncState.SIGNED_OUT, 0, null);
            return Result.success();
        }

        SyncStatusTracker.update(SyncStatusTracker.SyncState.SYNCING, 0, null);
        try {
            SyncEngine.Summary s = new SyncEngine(ctx).run(uid);
            if (s.failed == 0) {
                SyncManager.saveLastSync(ctx, System.currentTimeMillis());
                SyncStatusTracker.update(SyncStatusTracker.SyncState.SUCCESS, s.pushed + s.pulled, null);
                return Result.success();
            }
            SyncStatusTracker.update(SyncStatusTracker.SyncState.FAILED, s.pushed + s.pulled, s.firstError);
            return getRunAttemptCount() < MAX_ATTEMPTS ? Result.retry() : Result.failure();
        } catch (Exception e) {
            SyncStatusTracker.update(SyncStatusTracker.SyncState.FAILED, 0, e.getMessage());
            return getRunAttemptCount() < MAX_ATTEMPTS ? Result.retry() : Result.failure();
        }
    }
}
