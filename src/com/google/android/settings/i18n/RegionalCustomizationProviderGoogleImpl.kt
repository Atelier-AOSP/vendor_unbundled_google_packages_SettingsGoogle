/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.i18n

import android.app.backup.BackupHelper
import android.app.backup.BackupRestoreEventLogger
import android.content.Context
import android.content.Intent
import android.util.Log
import com.android.settings.i18n.RegionalCustomizationFeatureProvider

class RegionalCustomizationProviderGoogleImpl : RegionalCustomizationFeatureProvider {

    // ??? R8 removed stock's body: its only caller, SettingsBackupHelper, is behind the
    // read-only movement_settings_backup_enabled flag, which is off in stock.
    override fun getMovementBackupHelper(
        context: Context,
        logger: BackupRestoreEventLogger,
    ): BackupHelper = throw UnsupportedOperationException()

    override fun getEmoneyResetIntent(): Intent = EmoneyUtils.EMONEY_INTENT

    override fun isEmoneyResetServiceAvailable(context: Context): Boolean {
        val isAdmin = EmoneyUtils.isAdminUser(context)
        Log.d(TAG, "isAdmin:$isAdmin")
        if (EmoneyUtils.isOkAppVersionSufficient(context) && isAdmin) {
            val packageManager = context.packageManager
            if (
                packageManager.resolveContentProvider(
                    "com.google.android.apps.pixel.countrydetectionproxy",
                    0,
                ) == null
            ) {
                Log.d(TAG, "Authority could not be resolved")
                return true
            }
            if (EmoneyUtils.isDeviceInJapan(context)) {
                return true
            }
        }
        return false
    }

    companion object {
        private const val TAG = "RegionalCustomizationProviderGoogleImpl"
    }
}
