/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.onboarding

import android.app.backup.BackupHelper
import android.app.backup.BackupRestoreEventLogger
import android.content.Context
import com.android.settings.onboarding.OnboardingFeatureProvider

class OnboardingProviderGoogleImpl : OnboardingFeatureProvider {

    override fun markPreferenceHasChanged(context: Context, preferenceKey: String) {
        if (preferenceKey in preferenceKeyArraySet) {
            context
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(preferenceKey, true)
                .apply()
        }
    }

    override fun getSoundBackupHelper(
        context: Context,
        logger: BackupRestoreEventLogger,
    ): BackupHelper = SoundSettingsBackupHelper(context, logger, PREF_NAME)

    override fun getAccessibilityAppearanceBackupHelper(
        context: Context,
        logger: BackupRestoreEventLogger,
    ): BackupHelper = AccessibilityAppearanceBackupHelper(context, logger)

    companion object {
        private const val PREF_NAME = "backup_preference_pref"

        /** Preferences whose restore is skipped once the user has changed them. */
        private val preferenceKeyArraySet =
            setOf(
                SoundSettingsBackupHelper.KEY_SPATIAL_AUDIO,
                SoundSettingsBackupHelper.KEY_SPATIAL_AUDIO_WIRED_HEADPHONES,
                if (SoundSettingsBackupHelper.isAdaptiveVibrationSupportVendorControl()) {
                    SoundSettingsBackupHelper.KEY_ADAPTIVE_VIBRATION
                } else {
                    SoundSettingsBackupHelper.KEY_ADAPTIVE_ALERT_VIBRATION
                },
            )
    }
}
