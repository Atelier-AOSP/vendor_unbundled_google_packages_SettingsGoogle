/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system

import android.content.Context
import com.android.settings.system.DeviceDiagnosticsPreferenceController

class GoogleDeviceDiagnosticsPreferenceController(context: Context, preferenceKey: String) :
    DeviceDiagnosticsPreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int {
        return UNSUPPORTED_ON_DEVICE
    }
}
