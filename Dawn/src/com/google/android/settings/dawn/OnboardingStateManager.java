/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.util.Log;

import com.google.android.settings.dawn.proto.MyCommuteOnboardingState;

public class OnboardingStateManager {
    private static final String TAG = "OnboardingStateManager";

    public boolean hasCompletedOnboarding(String gaiaId, MyCommuteOnboardingState state) {
        if (gaiaId == null || gaiaId.isEmpty() || state == null) {
            Log.e(
                    TAG,
                    "GAIA ID or state is null or empty. The GAIA ID has not completed onboarding");
            return false;
        }
        return state.getCompletionTimestampsByGaiaId().containsKey(gaiaId);
    }

    public MyCommuteOnboardingState recordOnboardingCompletion(
            String gaiaId, MyCommuteOnboardingState state) {
        if (gaiaId == null || gaiaId.isEmpty()) {
            Log.e(TAG, "GAIA ID is null or empty. Cannot record completion.");
            return state;
        }
        if (state == null) {
            state = MyCommuteOnboardingState.getDefaultInstance();
        }
        long completionTimeMillis = System.currentTimeMillis();
        return state.toBuilder()
                .putCompletionTimestampsByGaiaId(gaiaId, completionTimeMillis)
                .build();
    }
}
