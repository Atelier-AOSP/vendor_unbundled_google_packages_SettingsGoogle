/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat

object JobSchedulerHelper {
    private const val TAG = "JobSchedulerHelper"
    private const val CLEANUP_JOB_ID = 1000

    fun scheduleCleanupJob(context: Context) {
        val jobScheduler = ContextCompat.getSystemService(context, JobScheduler::class.java)
        if (jobScheduler == null) {
            Log.e(TAG, "Unable to get JobScheduler service.")
            return
        }
        if (jobScheduler.allPendingJobs.any { it.id == CLEANUP_JOB_ID }) {
            Log.d(TAG, "Cleanup job is already scheduled. No need to schedule again.")
            return
        }
        val jobInfo =
            JobInfo.Builder(CLEANUP_JOB_ID, ComponentName(context, CleanupJobService::class.java))
                .setRequiresDeviceIdle(true)
                .setPersisted(true)
                .build()
        when (jobScheduler.schedule(jobInfo)) {
            JobScheduler.RESULT_SUCCESS -> Log.d(TAG, "Cleanup job scheduled successfully!")
            JobScheduler.RESULT_FAILURE -> Log.e(TAG, "Failed to schedule cleanup job.")
            else -> Log.e(TAG, "Cleanup job scheduling returned an unknown result code.")
        }
    }
}
