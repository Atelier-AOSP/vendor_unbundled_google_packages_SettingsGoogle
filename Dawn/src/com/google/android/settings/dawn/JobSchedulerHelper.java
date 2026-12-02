/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

public abstract class JobSchedulerHelper {
    private static final String TAG = "JobSchedulerHelper";
    private static final int CLEANUP_JOB_ID = 1000;

    public static void scheduleCleanupJob(Context context) {
        JobScheduler jobScheduler = context.getSystemService(JobScheduler.class);
        if (jobScheduler == null) {
            Log.e(TAG, "Unable to get JobScheduler service.");
            return;
        }
        if (isJobScheduled(jobScheduler)) {
            Log.d(TAG, "Cleanup job is already scheduled. No need to schedule again.");
            return;
        }
        int result =
                jobScheduler.schedule(
                        new JobInfo.Builder(
                                        CLEANUP_JOB_ID,
                                        new ComponentName(context, CleanupJobService.class))
                                .setRequiresDeviceIdle(true)
                                .setPersisted(true)
                                .build());
        if (result == JobScheduler.RESULT_SUCCESS) {
            Log.d(TAG, "Cleanup job scheduled successfully!");
            return;
        }
        Log.e(TAG, "Failed to schedule cleanup job. Result code: " + result);
    }

    private static boolean isJobScheduled(JobScheduler jobScheduler) {
        for (JobInfo jobInfo : jobScheduler.getAllPendingJobs()) {
            if (jobInfo.getId() == CLEANUP_JOB_ID) {
                return true;
            }
        }
        return false;
    }
}
