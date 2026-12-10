/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import com.android.onboarding.common.SETTINGS_GOOGLE
import com.android.onboarding.contracts.annotations.BackgroundOnboardingNode
import com.android.onboarding.contracts.annotations.OnboardingNode
import com.android.onboarding.control.OrchestratedTaskContract
import com.android.onboarding.utils.persistable.PersistableIntent
import com.android.onboarding.wizardmanager.actions.PersistableWizardResult

/** Setup wizard warranty step, run as an onboarding task. */
@OnboardingNode(
    component = SETTINGS_GOOGLE,
    name = "SuwWarrantyTask",
    background = BackgroundOnboardingNode(),
)
object SuwWarrantyTaskContract :
    OrchestratedTaskContract<PersistableIntent, PersistableWizardResult>() {
    override val inputType = PersistableIntent
    override val outputType = PersistableWizardResult
}
