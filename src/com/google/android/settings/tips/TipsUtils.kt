/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.tips

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import com.android.settings.Utils

object TipsUtils {
    const val TIPS_PACKAGE_NAME = "com.google.android.apps.tips"
    const val ACTION_LAUNCH_TIPS = "com.google.android.apps.tips.action.LAUNCH_TIP"
    const val EXTRA_CALLING_PACKAGE = "callingPackage"
    const val EXTRA_TIP_ID = "p"
    const val AVAILABLE_TIPS_SETTINGS_NAME = "available_tips"
    const val AVAILABLE_TIPS_DELIMITER = ","
    const val TIPS_PROVIDER_AUTHORITY = "com.google.android.apps.tips.contextual.provider"
    const val TIPS_PROVIDER_METHOD_BOTTOM_SHEET = "getBottomSheetIntent"
    const val TIPS_PROVIDER_ARG_TIP_ID = "tipId"
    const val TIPS_PROVIDER_RETURN_BUNDLE_KEY_LAUNCH_INTENT = "launchIntent"

    fun getIntentForTipsBottomSheet(context: Context, tipId: String): Intent? =
        try {
            context.contentResolver
                .call(
                    TIPS_PROVIDER_AUTHORITY,
                    TIPS_PROVIDER_METHOD_BOTTOM_SHEET,
                    null,
                    Bundle().apply { putString(TIPS_PROVIDER_ARG_TIP_ID, tipId) },
                )
                ?.getString(TIPS_PROVIDER_RETURN_BUNDLE_KEY_LAUNCH_INTENT)
                ?.let { Intent.parseUri(it, 0) }
        } catch (e: Exception) {
            null
        }

    fun tipsAppEnabled(context: Context): Boolean =
        Utils.isPackageEnabled(context, TIPS_PACKAGE_NAME)

    fun tipAvailable(context: Context, tipId: String): Boolean {
        val availableTips =
            Settings.Secure.getString(context.contentResolver, AVAILABLE_TIPS_SETTINGS_NAME)
                ?: return false
        return availableTips.split(AVAILABLE_TIPS_DELIMITER).contains(tipId)
    }

    fun getTipsDeeplink(context: Context, tipId: String): Intent =
        Intent(ACTION_LAUNCH_TIPS).apply {
            setPackage(TIPS_PACKAGE_NAME)
            putExtra(EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(EXTRA_TIP_ID, tipId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
}
