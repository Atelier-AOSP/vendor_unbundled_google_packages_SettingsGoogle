/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import com.google.android.settings.dawn.proto.MyCommuteOnboardingState;

public interface OnboardingStateCallback {
    void onError(Exception e);

    void onStateLoaded(MyCommuteOnboardingState state);
}
