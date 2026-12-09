package com.unilus.livestocktraceability.utils.security;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;

import com.unilus.livestocktraceability.ui.auth.LockActivity;

/**
 * App-wide lock gate. The app starts locked and re-locks when it has been in
 * the background for longer than {@link #RELOCK_AFTER_MS}. While locked, any
 * activity that comes to the foreground immediately gets a {@link LockActivity}
 * pushed on top of it, which asks the user for their device biometric / PIN /
 * pattern / password.
 */
public final class AppLock implements Application.ActivityLifecycleCallbacks {
    /** How long the app may stay in the background before it re-locks. */
    static final long RELOCK_AFTER_MS = 30_000L;

    private static AppLock instance;

    private boolean locked = true;
    private boolean lockScreenShowing = false;
    private int startedActivities = 0;
    private long backgroundedAt = 0L;

    private AppLock() {
    }

    public static synchronized void install(Application app) {
        if (instance == null) {
            instance = new AppLock();
            app.registerActivityLifecycleCallbacks(instance);
        }
    }

    public static synchronized AppLock get() {
        return instance;
    }

    public synchronized boolean isLocked() {
        return locked;
    }

    public synchronized void unlock() {
        locked = false;
    }

    public synchronized void lock() {
        locked = true;
    }

    // ── Lifecycle ──

    @Override
    public void onActivityStarted(Activity activity) {
        synchronized (this) {
            if (startedActivities == 0 && !locked && backgroundedAt != 0
                    && SystemClock.elapsedRealtime() - backgroundedAt > RELOCK_AFTER_MS) {
                locked = true;
            }
            startedActivities++;

            if (activity instanceof LockActivity) {
                lockScreenShowing = true;
                return;
            }
            if (locked && !lockScreenShowing) {
                lockScreenShowing = true;
                activity.startActivity(new Intent(activity, LockActivity.class));
            }
        }
    }

    @Override
    public void onActivityStopped(Activity activity) {
        synchronized (this) {
            startedActivities = Math.max(0, startedActivities - 1);
            if (startedActivities == 0) {
                backgroundedAt = SystemClock.elapsedRealtime();
            }
        }
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (activity instanceof LockActivity) {
            synchronized (this) {
                lockScreenShowing = false;
            }
        }
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }
}
