/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.app.job.JobParameters
import android.app.job.JobService
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CleanupJobService : JobService() {
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    override fun onStartJob(params: JobParameters): Boolean {
        Log.d(TAG, "Cleanup job started.")
        serviceScope.launch {
            try {
                performCleanup()
                Log.d(TAG, "Cleanup job finished successfully.")
                jobFinished(params, false)
            } catch (e: Exception) {
                Log.e(TAG, "An unexpected error occurred during cleanup job.", e)
                jobFinished(params, true)
            }
        }
        Log.d(TAG, "Cleanup job now running in the background.")
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        Log.w(TAG, "Cleanup job was cancelled or stopped by the system.")
        serviceJob.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }

    private suspend fun performCleanup() {
        val repository = OnboardingStateRepository(applicationContext)
        if (repository.performFullCleanup()) {
            Log.d(TAG, "Cleanup logic completed, and the state file was modified.")
        } else {
            Log.d(TAG, "Cleanup logic completed, no modifications were necessary.")
        }
    }

    companion object {
        private const val TAG = "CleanupJobService"
    }
}
