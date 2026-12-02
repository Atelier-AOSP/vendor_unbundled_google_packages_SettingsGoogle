/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch

import android.app.settings.SettingsEnums
import android.content.Context
import android.os.SystemProperties
import androidx.preference.Preference
import com.android.settings.metrics.PreferenceActionMetricsProvider
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.metadata.MUSTPASS_SET
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.PreferenceSummaryProvider
import com.android.settingslib.metadata.PreferenceTitleProvider
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.SwitchPreference
import com.android.settingslib.metadata.preferencesapi.preconditions.PreconditionStability
import com.android.settingslib.preference.SwitchPreferenceBinding
import com.google.android.settings.R
import com.google.android.settings.touch.TouchSensitivityPreferenceController.TOUCH_SENSITIVITY_ENABLED
import com.google.android.settings.touch.TouchSensitivityPreferenceController.TOUCH_SENSITIVITY_PROP

/** Increased touch sensitivity, for use with screen protectors. */
class TouchSensitivitySwitchPreference :
    SwitchPreference(TOUCH_SENSITIVITY_ENABLED, R.string.touch_sensitivity_enabled_purpose),
    SwitchPreferenceBinding,
    PreferenceAvailabilityProvider,
    PreferenceTitleProvider,
    PreferenceSummaryProvider,
    PreferenceActionMetricsProvider,
    Preference.OnPreferenceChangeListener {

    override val keywords: Int
        get() = R.string.keywords_touch_sensitivity

    override val availabilityDescription: String =
        "The device must support showing the touch sensitivity settings."

    override val preferenceActionMetrics: Int
        get() = SettingsEnums.ACTION_TOUCH_SENSITIVITY_CHANGED

    override val sensitivityLevel: Int
        get() = SensitivityLevel.NO_SENSITIVITY

    override fun tags(context: Context) = arrayOf(TAG_INCREASED_SENSITIVITY, MUSTPASS_SET)

    override fun getTitle(context: Context): CharSequence =
        context.getString(
            if (isScreenProtectorNotificationV2(context)) R.string.touch_sensitivity_title_v2
            else R.string.touch_sensitivity_title
        )

    override fun getSummary(context: Context): CharSequence =
        context.getString(
            if (isScreenProtectorNotificationV2(context)) R.string.touch_sensitivity_summary_v2
            else R.string.touch_sensitivity_summary
        )

    override fun getAvailabilityStability(): PreconditionStability =
        PreconditionStability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context): Boolean =
        context.resources.getBoolean(R.bool.config_show_touch_sensitivity)

    override fun storage(context: Context): KeyValueStore =
        SettingsSecureStore.get(context).apply { setDefaultValue(TOUCH_SENSITIVITY_ENABLED, false) }

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any?): Boolean {
        SystemProperties.set(TOUCH_SENSITIVITY_PROP, if (newValue as Boolean) "1" else "0")
        return true
    }

    private fun isScreenProtectorNotificationV2(context: Context) =
        context.resources.getBoolean(R.bool.config_screen_protector_notification_v2)

    companion object {
        private const val TAG_INCREASED_SENSITIVITY = "increased_sensitivity"
    }
}
