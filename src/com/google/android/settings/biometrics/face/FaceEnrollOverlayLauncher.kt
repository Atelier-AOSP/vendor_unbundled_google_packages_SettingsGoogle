/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.face

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.UserHandle
import android.util.Log
import com.google.android.settings.R.string.config_face_enroll_traffic_light_package

private const val TAG = "FaceEnrollTrampoline"

class FaceEnrollOverlayLauncher(private val activity: Activity) {

    fun maybeLaunchOverlayParticipationFlow(intent: Intent): Boolean {
        val overlayIntent =
            Intent()
                .setComponent(
                    ComponentName(
                        "com.google.android.apps.overlay",
                        "com.google.android.apps.vision.overlay.internal.setupwizard." +
                            "SetupWizardFaceEnrollActivity",
                    )
                )
                .putExtra(
                    "face_action",
                    "com.google.android.settings.future.biometrics.faceenroll.action.ENROLL",
                )
                .putExtra(
                    "face_package",
                    activity.getString(config_face_enroll_traffic_light_package),
                )
                .putExtras(intent)
        if (activity.launchedFromPackage != activity.packageName) {
            overlayIntent.removeExtra(Intent.EXTRA_USER_ID)
        }
        val userHandle = activity.user
        if (!doesProfileResolveIntent(activity, activity.packageManager, overlayIntent, userHandle)) {
            Log.i(
                TAG,
                "No matches; can't use Overlay for new participation flow in profile $userHandle",
            )
            return false
        }
        Log.i(TAG, "Found match; launching Overlay participation flow in profile $userHandle")
        return try {
            activity.startActivityForResult(overlayIntent, REQUEST_CODE_PARTICIPATION)
            Log.i(TAG, "Overlay launched successfully")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Error launching Overlay", e)
            false
        }
    }

    companion object {
        private const val REQUEST_CODE_PARTICIPATION = 2
    }
}

private fun doesProfileResolveIntent(
    context: Context,
    packageManager: PackageManager,
    intent: Intent,
    userHandle: UserHandle,
): Boolean {
    val userPackageManager = context.createContextAsUser(userHandle, 0).packageManager
    Log.d(TAG, "Ensuring Overlay is enabled for userId: ${userHandle.identifier}")
    try {
        userPackageManager.setApplicationEnabledSetting(
            "com.google.android.apps.overlay",
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            0,
        )
    } catch (e: IllegalArgumentException) {
        Log.w(
            TAG,
            "Unable to enable Overlay in handle $userHandle" +
                ". Will try to resolve the intent anyway.",
            e,
        )
    }
    Log.d(TAG, "Checking if Overlay Intent resolves in $userHandle")
    val resolveInfo =
        packageManager.resolveActivityAsUser(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY,
            userHandle.identifier,
        )
    Log.d(TAG, "ResolveInfo is: $resolveInfo")
    return resolveInfo != null
}
