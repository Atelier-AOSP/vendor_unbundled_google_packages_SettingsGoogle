/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.metrics

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

/** Records the setup wizard completion time for BiometricsEnrollmentTimeline. */
class SetupWizardFinishedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (ACTION_SETUP_WIZARD_FINISHED != intent?.action) {
            return
        }
        val pendingResult = goAsync()
        val repository = context?.let { BiometricDataStoreRepository.getInstance(it) }
        repository?.scope?.launch {
            try {
                repository.recordSetupComplete()
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private companion object {
        const val ACTION_SETUP_WIZARD_FINISHED =
            "com.google.android.setupwizard.SETUP_WIZARD_FINISHED"
    }
}
