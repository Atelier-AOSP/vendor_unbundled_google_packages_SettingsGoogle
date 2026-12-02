/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch

import android.app.settings.SettingsEnums
import android.content.Context
import com.android.settings.metrics.PreferenceActionMetricsProvider
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.SwitchPreference
import com.android.settingslib.metadata.preferencesapi.preconditions.PreconditionStability
import com.google.android.settings.R
import com.google.android.settings.touch.AdaptiveTouchSensitivityPreferenceController.ADAPTIVE_TOUCH_SENSITIVITY_ENABLED

class AdaptiveTouchSensitivitySwitchPreference :
    SwitchPreference(
        ADAPTIVE_TOUCH_SENSITIVITY_ENABLED,
        R.string.adaptive_touch_sensitivity_enabled_purpose,
        R.string.adaptive_touch_sensitivity_title,
        R.string.adaptive_touch_sensitivity_summary,
    ),
    PreferenceActionMetricsProvider,
    PreferenceAvailabilityProvider {

    override val keywords: Int
        get() = R.string.keywords_touch_sensitivity_settings

    override val availabilityDescription: String =
        "The device must support adaptive touch sensitivity."

    override val preferenceActionMetrics: Int
        get() = SettingsEnums.ACTION_ADAPTIVE_TOUCH_SENSITIVITY_CHANGED

    override val sensitivityLevel: Int
        get() = SensitivityLevel.NO_SENSITIVITY

    override fun tags(context: Context) = arrayOf(TAG_ADAPTIVE_TOUCH)

    override fun getAvailabilityStability(): PreconditionStability =
        PreconditionStability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context): Boolean =
        context.resources.getBoolean(R.bool.config_adaptive_touch_sensitivity_enabled)

    override fun storage(context: Context): KeyValueStore = getDataStore(context)

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    companion object {
        private const val TAG_ADAPTIVE_TOUCH = "adaptive_touch"

        private fun getDataStore(context: Context): KeyValueStore =
            SettingsSecureStore.get(context).apply {
                setDefaultValue(ADAPTIVE_TOUCH_SENSITIVITY_ENABLED, true)
            }
    }
}
