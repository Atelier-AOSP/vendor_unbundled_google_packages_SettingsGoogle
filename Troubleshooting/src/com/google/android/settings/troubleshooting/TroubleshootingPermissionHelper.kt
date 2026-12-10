/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.troubleshooting

import android.app.Activity
import android.util.Log

/** Lets only Pixel Troubleshooting and Settings itself start the troubleshooting screens. */
object TroubleshootingPermissionHelper {
    private const val TAG = "TroubleshootingPermissionHelper"
    private const val PIXEL_SUPPORT_PACKAGE = "com.google.android.apps.pixel.support"

    fun isCallerAuthorized(activity: Activity): Boolean {
        val callingPackage = activity.callingPackage
        if (callingPackage == PIXEL_SUPPORT_PACKAGE || callingPackage == activity.packageName) {
            Log.i(TAG, "Authorized caller found: $callingPackage.")
            return true
        }
        Log.e(TAG, "Unauthorized caller found: $callingPackage.")
        return false
    }
}
