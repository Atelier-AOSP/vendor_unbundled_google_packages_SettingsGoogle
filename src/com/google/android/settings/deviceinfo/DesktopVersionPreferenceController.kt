/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.deviceinfo

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Shows the desktop OS version in About phone when the build has one. */
class DesktopVersionPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (DesktopVersionUtils.getDesktopVersion().isNotEmpty()) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }

    override fun getSummary(): CharSequence = DesktopVersionUtils.getDesktopVersion()
}
