/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.onboarding

import android.app.backup.BackupRestoreEventLogger

/** Logs the accessibility appearance (Simple view) backup and restore events. */
class AccessibilityAppearanceEventLogger(private val logger: BackupRestoreEventLogger) {

    fun onDataBackup(dataType: String) {
        logger.logItemsBackedUp(dataType, 1)
    }

    fun onDataRestore(dataType: String) {
        logger.logItemsRestored(dataType, 1)
    }

    fun onDataRestoreFailure(dataType: String, error: String) {
        logger.logItemsRestoreFailed(dataType, 1, error)
    }

    companion object {
        val TYPE_CURRENT_USER_SETTINGS = "simple_view:current_user_settings"
        val TYPE_PREVIOUS_USER_SETTINGS = "simple_view:previous_user_settings"
    }
}
