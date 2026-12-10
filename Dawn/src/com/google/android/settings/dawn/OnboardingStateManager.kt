/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.util.Log
import com.google.android.settings.dawn.proto.MyCommuteOnboardingState

class OnboardingStateManager {

    fun hasCompletedOnboarding(accountName: String?, state: MyCommuteOnboardingState?): Boolean {
        val name = accountName?.takeIf { it.isNotEmpty() } ?: return false
        return state?.completionTimestampsByAccountNameMap?.containsKey(name) ?: false
    }

    fun recordOnboardingCompletion(
        accountName: String?,
        state: MyCommuteOnboardingState?,
    ): MyCommuteOnboardingState {
        if (accountName.isNullOrEmpty()) {
            Log.e(TAG, "Account name is null or empty. Cannot record completion.")
            return state ?: MyCommuteOnboardingState.getDefaultInstance()
        }
        return (state ?: MyCommuteOnboardingState.getDefaultInstance())
            .toBuilder()
            .putCompletionTimestampsByAccountName(accountName, System.currentTimeMillis())
            .build()
    }

    companion object {
        private const val TAG = "OnboardingStateManager"
    }
}
