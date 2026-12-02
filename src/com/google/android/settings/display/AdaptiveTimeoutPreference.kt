/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display

import android.app.ActivityManager
import android.app.settings.SettingsEnums
import android.content.Context
import android.provider.Settings
import androidx.preference.Preference
import com.android.settings.metrics.PreferenceActionMetricsProvider
import com.android.settingslib.datastore.KeyValueStoreDelegate
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.datastore.SettingsStore
import com.android.settingslib.metadata.BooleanValuePreference
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.preferencesapi.preconditions.PreconditionStability
import com.android.settingslib.preference.PreferenceBindingPlaceholder
import com.android.settingslib.preference.SwitchPreferenceBinding
import com.google.android.settings.R

class AdaptiveTimeoutPreference :
    BooleanValuePreference,
    SwitchPreferenceBinding,
    PreferenceBindingPlaceholder,
    PreferenceAvailabilityProvider,
    PreferenceActionMetricsProvider,
    Preference.OnPreferenceClickListener {

    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.contextual_screen_timeout_enabled_purpose

    override val title: Int
        get() = R.string.contextual_timeout_title

    override val summary: Int
        get() = R.string.contextual_timeout_description

    override val preferenceActionMetrics: Int
        get() = SettingsEnums.ACTION_ADAPTIVE_TIMEOUT_CHANGED

    override val sensitivityLevel: Int
        get() = SensitivityLevel.NO_SENSITIVITY

    override val availabilityDescription = "The device must support adaptive timeout."

    override val supportsWrite = true

    override fun getAvailabilityStability() = PreconditionStability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context) =
        context.resources.getBoolean(R.bool.config_early_screen_timeout_detector_enabled)

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.onPreferenceClickListener = this
    }

    override fun onPreferenceClick(preference: Preference): Boolean {
        ContextualTimeoutPreferenceController.userAppliedSetting(preference.context)
        return true
    }

    override fun tags(context: Context) = arrayOf(TAG_ADAPTIVE_TIMEOUT)

    override fun storage(context: Context) =
        AdaptiveTimeoutStore(context, SettingsSecureStore.get(context))

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    @Suppress("UNCHECKED_CAST")
    class AdaptiveTimeoutStore(
        private val context: Context,
        private val settingsStore: SettingsStore,
    ) : KeyValueStoreDelegate {

        override val keyValueStoreDelegate
            get() = settingsStore

        override fun <T : Any> getDefaultValue(key: String, valueType: Class<T>) =
            DEFAULT_VALUE.toBoolean() as T

        override fun <T : Any> getValue(key: String, valueType: Class<T>) =
            Settings.Secure.getIntForUser(
                    context.contentResolver,
                    key,
                    DEFAULT_VALUE,
                    ActivityManager.getCurrentUser(),
                )
                .toBoolean() as T

        override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
            Settings.Secure.putIntForUser(
                context.contentResolver,
                key,
                (value as Boolean).toInt(),
                ActivityManager.getCurrentUser(),
            )
        }

        private fun Int.toBoolean() = this != 0

        private fun Boolean.toInt() = if (this) 1 else 0
    }

    companion object {
        const val KEY = Settings.Secure.CONTEXTUAL_SCREEN_TIMEOUT_ENABLED
        private const val TAG_ADAPTIVE_TIMEOUT = "adaptive_timeout"
        private const val DEFAULT_VALUE = 0
    }
}
