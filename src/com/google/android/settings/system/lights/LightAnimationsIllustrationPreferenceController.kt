/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.content.Context
import com.android.settings.core.BasePreferenceController
import com.android.settings.utils.DesktopSettingsUtils
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker

class LightAnimationsIllustrationPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (
            !DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(mContext) &&
                LightAvailabilityChecker(mContext).deviceHasLights()
        ) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}
