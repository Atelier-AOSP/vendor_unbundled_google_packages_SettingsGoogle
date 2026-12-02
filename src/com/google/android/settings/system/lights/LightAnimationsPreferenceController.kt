/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.content.Context
import com.android.settings.core.BasePreferenceController
import com.android.settings.utils.DesktopSettingsUtils
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker

/** Entry to the Light animations page in System settings. */
open class LightAnimationsPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    protected val lightChecker by lazy { LightAvailabilityChecker(mContext) }

    override fun getAvailabilityStatus(): Int =
        if (
            DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(mContext) ||
                !lightChecker.deviceHasLights()
        ) {
            UNSUPPORTED_ON_DEVICE
        } else {
            AVAILABLE
        }
}
