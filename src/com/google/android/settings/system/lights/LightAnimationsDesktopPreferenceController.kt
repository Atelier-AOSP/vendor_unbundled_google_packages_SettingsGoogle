/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.content.Context
import com.android.settings.utils.DesktopSettingsUtils

/** Entry to the Light animations page in the desktop Device settings. */
class LightAnimationsDesktopPreferenceController(context: Context, preferenceKey: String) :
    LightAnimationsPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (
            DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(mContext) &&
                lightChecker.deviceHasLights()
        ) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}
