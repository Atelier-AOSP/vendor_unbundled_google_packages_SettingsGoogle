/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResult
import com.android.onboarding.common.SETTINGS_GOOGLE
import com.android.onboarding.contracts.OnboardingActivityApiContract
import com.android.onboarding.contracts.annotations.ForegroundOnboardingNode
import com.android.onboarding.contracts.annotations.OnboardingNode
import com.android.onboarding.control.annotations.HasTaskAlternative

/** [SuwWarrantyActivity] as an onboarding node; [SuwWarrantyTask] falls back to it. */
@OnboardingNode(
    component = SETTINGS_GOOGLE,
    name = "SuwWarranty",
    foreground = ForegroundOnboardingNode(uiType = ForegroundOnboardingNode.UiType.EDUCATION),
)
@HasTaskAlternative(task = SuwWarrantyTaskContract::class)
object SuwWarrantyActivityContract : OnboardingActivityApiContract<Intent, ActivityResult>() {
    override fun performCreateIntent(context: Context, arg: Intent) = arg

    override fun performExtractArgument(intent: Intent) = intent

    override fun performSetResult(result: ActivityResult) = result

    override fun performParseResult(result: ActivityResult) = result
}
