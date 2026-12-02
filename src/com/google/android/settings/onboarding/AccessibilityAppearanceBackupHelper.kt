/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.onboarding

import android.app.backup.BackupDataInputStream
import android.app.backup.BackupDataOutput
import android.app.backup.BackupHelper
import android.app.backup.BackupRestoreEventLogger
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Backs up and restores the Simple view (Matcha) accessibility appearance settings. */
class AccessibilityAppearanceBackupHelper(
    private val context: Context,
    logger: BackupRestoreEventLogger,
) : BackupHelper {

    private val mAccessibilityAppearanceEventLogger = AccessibilityAppearanceEventLogger(logger)
    private val mBackupKeyMap =
        mapOf(
            KEY_PREVIOUS_USER_SETTINGS to
                AccessibilityAppearanceEventLogger.TYPE_PREVIOUS_USER_SETTINGS,
            KEY_CURRENT_USER_SETTINGS to
                AccessibilityAppearanceEventLogger.TYPE_CURRENT_USER_SETTINGS,
        )

    override fun performBackup(
        oldState: ParcelFileDescriptor,
        data: BackupDataOutput,
        newState: ParcelFileDescriptor,
    ) {
        backupPreviousSettings(data)
        backupCurrentSettings(data)
    }

    override fun restoreEntity(data: BackupDataInputStream) {
        val size = data.size()
        val bytes = ByteArray(size)
        try {
            data.read(bytes, 0, size)
            if (size == 0) return
            val key = data.key
            val value = String(bytes, Charsets.UTF_8)
            when (key) {
                KEY_PREVIOUS_USER_SETTINGS -> overrideAccessibilityAppearanceSettings(key, value)
                KEY_CURRENT_USER_SETTINGS -> restoreCurrentAccessibilityAppearance(key, value)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load BackupDataInputStream.", e)
        }
    }

    override fun writeNewStateDescription(newState: ParcelFileDescriptor) {}

    private fun overrideAccessibilityAppearanceSettings(key: String, value: String) {
        Log.i(TAG, "Override $key = $value")
        callProvider(
            mBackupKeyMap[key]!!,
            METHOD_SET_CONFIGS,
            EXTRA_OVERRIDE_PREVIOUS_SETTINGS,
            value,
        )
    }

    private fun restoreCurrentAccessibilityAppearance(key: String, value: String) {
        Log.i(TAG, "Restore $key = $value")
        callProvider(
            mBackupKeyMap[key]!!,
            METHOD_RESTORE_CONFIGS,
            EXTRA_RESTORE_CURRENT_SETTINGS,
            value,
        )
    }

    private fun callProvider(dataType: String, method: String, extra: String, value: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val extras = Bundle()
                extras.putString(extra, value)
                context.contentResolver.call(
                    ACCESSIBILITY_APPEARANCE_PROVIDER_URI,
                    method,
                    null,
                    extras,
                )
                mAccessibilityAppearanceEventLogger.onDataRestore(dataType)
            } catch (e: Exception) {
                mAccessibilityAppearanceEventLogger.onDataRestoreFailure(dataType, e.toString())
                Log.e(TAG, e.toString())
            }
        }
    }

    private fun backupPreviousSettings(data: BackupDataOutput) {
        val result =
            context.contentResolver.call(
                ACCESSIBILITY_APPEARANCE_PROVIDER_URI,
                METHOD_GET_PREVIOUS_CONFIGS,
                null,
                null,
            )
        val featureSwitchStatus = result?.getString(EXTRA_FEATURE_SWITCH_STATUS) ?: "false"
        val value =
            StringBuilder()
                .apply {
                    append(featureSwitchStatus)
                    if (featureSwitchStatus == "true") {
                        for (extra in PREVIOUS_SETTINGS_EXTRAS) {
                            append(",")
                            append(result?.getString(extra))
                        }
                    }
                }
                .toString()
        Log.i(TAG, "BackupAllPreviousValues: $value")
        writeBackupData(data, KEY_PREVIOUS_USER_SETTINGS, value)
        mAccessibilityAppearanceEventLogger.onDataBackup(
            AccessibilityAppearanceEventLogger.TYPE_PREVIOUS_USER_SETTINGS
        )
    }

    private fun backupCurrentSettings(data: BackupDataOutput) {
        val result =
            context.contentResolver.call(
                ACCESSIBILITY_APPEARANCE_PROVIDER_URI,
                METHOD_GET_CURRENT_CONFIGS,
                null,
                null,
            )
        val value = result?.getString(EXTRA_CURRENT_CONFIGS) ?: ""
        Log.i(TAG, "BackupAllCurrentValues: $value")
        writeBackupData(data, KEY_CURRENT_USER_SETTINGS, value)
        mAccessibilityAppearanceEventLogger.onDataBackup(
            AccessibilityAppearanceEventLogger.TYPE_CURRENT_USER_SETTINGS
        )
    }

    private fun writeBackupData(data: BackupDataOutput, key: String, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        try {
            data.writeEntityHeader(key, bytes.size)
            data.writeEntityData(bytes, bytes.size)
        } catch (e: IOException) {
            Log.e(TAG, "WriteBackupData() is failed for $key", e)
        }
    }

    companion object {
        private const val TAG = "AccessibilityAppearanceBackupHelper"
        private const val KEY_PREVIOUS_USER_SETTINGS =
            "key_matcha_backup_all_previous_user_settings"
        private const val KEY_CURRENT_USER_SETTINGS = "key_matcha_backup_all_current_user_settings"

        private const val METHOD_GET_PREVIOUS_CONFIGS =
            "METHOD_GET_PREVIOUS_ACCESSIBILITY_APPEARANCE_CONFIGS"
        private const val METHOD_GET_CURRENT_CONFIGS =
            "METHOD_GET_CURRENT_ACCESSIBILITY_APPEARANCE_CONFIGS"
        private const val METHOD_SET_CONFIGS = "METHOD_SET_ACCESSIBILITY_APPEARANCE_CONFIGS"
        private const val METHOD_RESTORE_CONFIGS = "METHOD_RESTORE_ACCESSIBILITY_APPEARANCE_CONFIGS"

        private const val EXTRA_FEATURE_SWITCH_STATUS = "MATCHA_BACKUP_FEATURE_SWITCH_STATUS"
        private const val EXTRA_CURRENT_CONFIGS =
            "MATCHA_BACKUP_CURRENT_ACCESSIBILITY_APPEARANCE_CONFIGS"
        private const val EXTRA_OVERRIDE_PREVIOUS_SETTINGS =
            "MATCHA_OVERRIDE_PREVIOUS_ACCESSIBILITY_APPEARANCE_SETTINGS"
        private const val EXTRA_RESTORE_CURRENT_SETTINGS =
            "MATCHA_RESTORE_CURRENT_ACCESSIBILITY_APPEARANCE_SETTINGS"

        /** Values appended, in this order, after the feature switch status. */
        private val PREVIOUS_SETTINGS_EXTRAS =
            listOf(
                "MATCHA_BACKUP_DISPLAY_SIZE",
                "MATCHA_BACKUP_FONT_SIZE",
                "MATCHA_BACKUP_NAVIGATION_MODE",
                "MATCHA_BACKUP_NAVIGATION_MODE_CONFIG",
                "MATCHA_BACKUP_TOUCH_TIME",
                "MATCHA_BACKUP_GRID_OPTION",
                "MATCHA_BACKUP_INIT_TIME",
            )

        val ACCESSIBILITY_APPEARANCE_PROVIDER_URI: Uri =
            Uri.Builder()
                .scheme("content")
                .authority("com.android.settings.matcha.accessibilityappearanceprovider")
                .build()
    }
}
