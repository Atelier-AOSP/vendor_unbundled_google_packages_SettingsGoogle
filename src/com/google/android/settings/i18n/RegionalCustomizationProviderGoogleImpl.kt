/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.i18n

import android.app.backup.BackupHelper
import android.app.backup.BackupRestoreEventLogger
import android.content.Context
import com.android.settings.i18n.RegionalCustomizationFeatureProvider

class RegionalCustomizationProviderGoogleImpl : RegionalCustomizationFeatureProvider {

    // ??? R8 removed stock's body: its only caller, SettingsBackupHelper, is behind the
    // read-only movement_settings_backup_enabled flag, which is off in stock.
    override fun getMovementBackupHelper(
        context: Context,
        logger: BackupRestoreEventLogger,
    ): BackupHelper = throw UnsupportedOperationException()
}
