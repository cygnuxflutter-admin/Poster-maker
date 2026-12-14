package com.festival.flyer.postermaker.utils;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.festival.flyer.postermaker.BuildConfig;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

/**
 * Zero-bloat periodic JobService running once every 12 hours (~0.1-2s per run).
 * Refreshes Firebase Remote Config in the background when online and switches the
 * festival app icon automatically on scheduled start/end dates (even if the user
 * hasn't opened the app recently).
 */
public class MailER_FestivalIconJobService extends JobService {

    private static final String TAG = "FestivalIconJob";
    private static final int JOB_ID = 4912;
    private static final long INTERVAL_MS = 12L * 60L * 60L * 1000L; // 12 hours
    private static final long FETCH_INTERVAL_SEC = BuildConfig.DEBUG ? 0L : 3600L;

    public static void schedule(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return;
        try {
            Context appCtx = context.getApplicationContext();
            JobScheduler scheduler = (JobScheduler) appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (scheduler == null) return;

            // Avoid rescheduling and resetting the 12-hour countdown if already scheduled
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (scheduler.getPendingJob(JOB_ID) != null) {
                    return;
                }
            } else {
                for (JobInfo info : scheduler.getAllPendingJobs()) {
                    if (info.getId() == JOB_ID) {
                        return;
                    }
                }
            }

            ComponentName component = new ComponentName(appCtx, MailER_FestivalIconJobService.class);
            JobInfo.Builder builder = new JobInfo.Builder(JOB_ID, component)
                    .setPeriodic(INTERVAL_MS)
                    .setPersisted(true);

            scheduler.schedule(builder.build());
            Log.d(TAG, "Scheduled 12-hour festival icon check job.");
        } catch (Exception e) {
            Log.w(TAG, "Unable to schedule festival icon job: " + e.getMessage());
        }
    }

    private boolean isAppInForeground() {
        try {
            return ProcessLifecycleOwner.get()
                    .getLifecycle()
                    .getCurrentState()
                    .isAtLeast(Lifecycle.State.STARTED);
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        if (isAppInForeground()) {
            Log.d(TAG, "App is in foreground; icon switch deferred until background.");
            jobFinished(params, false);
            return false;
        }

        final Context appCtx = getApplicationContext();
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            rc.fetch(FETCH_INTERVAL_SEC)
                    .continueWithTask(fetchTask -> fetchTask.isSuccessful() ? rc.activate() : Tasks.forResult(false))
                    .addOnCompleteListener(task -> {
                        try {
                            if (!isAppInForeground()) {
                                MailER_AppIconManager.applyPendingIconOnBackground(appCtx);
                            } else {
                                Log.d(TAG, "App entered foreground during fetch; deferring icon switch.");
                            }
                        } catch (Exception e) {
                            Log.w(TAG, "Festival icon job apply error: " + e.getMessage());
                        } finally {
                            jobFinished(params, false);
                        }
                    });
            return true;
        } catch (Exception e) {
            Log.w(TAG, "RemoteConfig unavailable in job, using cached/default schedule: " + e.getMessage());
            try {
                if (!isAppInForeground()) {
                    MailER_AppIconManager.applyPendingIconOnBackground(appCtx);
                }
            } catch (Exception ignored) {}
            jobFinished(params, false);
            return false;
        }
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
