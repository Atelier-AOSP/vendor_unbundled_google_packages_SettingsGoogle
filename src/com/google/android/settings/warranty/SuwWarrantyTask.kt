/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.onboarding.control.OrchestratedResult
import com.android.onboarding.control.OrchestratedTask
import com.android.onboarding.utils.persistable.PersistableIntent
import com.android.onboarding.wizardmanager.actions.PersistableWizardResult
import com.google.android.setupcompat.util.WizardManagerHelper

/**
 * Skips the warranty step in the background when there is nothing to show, and otherwise forwards
 * to [SuwWarrantyActivity].
 */
class SuwWarrantyTask(
    private val getWarrantyInfos: (Context) -> List<WarrantyInfo> = {
        WarrantyManager(it).getWarrantyInfos()
    }
) : OrchestratedTask<PersistableIntent, PersistableWizardResult, SuwWarrantyTaskContract>() {

    override val contract = SuwWarrantyTaskContract

    private val fallbackActivityLauncher =
        registerForContractResult(SuwWarrantyActivityContract, CALLBACK_SHORT) { activityResult ->
            val data = activityResult.data?.let { PersistableIntent(it) }
            result(PersistableWizardResult(activityResult.resultCode, data))
        }

    override suspend fun runTask(
        input: PersistableIntent
    ): OrchestratedResult<PersistableWizardResult> {
        val intent = input.toIntent()
        val isInitialSetupWizard = WizardManagerHelper.isInitialSetupWizard(intent)
        if (isInitialSetupWizard && getWarrantyInfos(context).isNotEmpty()) {
            Log.v(TAG, "Forwarding to activity.")
            return fallbackActivityLauncher.launch(intent)
        }
        Log.w(TAG, "Warranty page skipped, isInitSuw=$isInitialSetupWizard, or warranty is empty")
        return result(PersistableWizardResult(Activity.RESULT_FIRST_USER))
    }

    companion object {
        private const val TAG = "SuwWarrantyTask"
    }
}
