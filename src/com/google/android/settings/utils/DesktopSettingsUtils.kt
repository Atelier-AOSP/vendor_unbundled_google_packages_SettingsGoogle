/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.utils

import android.content.Context

// Stock is abstract only because R8 found no instantiation.
class DesktopSettingsUtils {
    companion object {
        // ???: stock returns a constant here; the condition R8 folded it from is unknown.
        fun shouldShowTwaAppLimitsWarning(context: Context): Boolean = false
    }
}
