/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.app.settings.SettingsEnums
import android.content.Context
import android.os.VibrationAttributes
import android.provider.Settings.System.VIBRATE_ON
import androidx.preference.Preference
import androidx.preference.TwoStatePreference
import com.android.settings.accessibility.playVibrationSettingsPreview
import com.android.settings.metrics.PreferenceActionMetricsProvider
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.HandlerExecutor
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.datastore.SettingsStore
import com.android.settingslib.metadata.BooleanValuePreference
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.preferencesapi.preconditions.PreconditionStability
import com.android.settingslib.widget.MainSwitchPreferenceBinding
import com.google.android.settings.R

class AdaptiveVibrationMainSwitchPreference(
    private val mainVibrationStore: KeyValueStore,
    private val adaptiveVibrationStore: AdaptiveVibrationMainSwitchStore,
) :
    BooleanValuePreference,
    MainSwitchPreferenceBinding,
    PreferenceAvailabilityProvider,
    PreferenceActionMetricsProvider,
    Preference.OnPreferenceChangeListener {

    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.adaptive_haptics_v2_enable_purpose

    override val title: Int
        get() = R.string.adaptive_vibration_toggle_title

    override val indexable: Boolean
        get() = false

    override val availabilityDescription: String =
        "The device must have support adaptive alert vibration."

    override val preferenceActionMetrics: Int
        get() = SettingsEnums.ACTION_ADAPTIVE_VIBRATION_CHANGED

    override val supportsWrite: Boolean = true

    override fun getAvailabilityStability(): PreconditionStability =
        PreconditionStability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context): Boolean =
        context.resources.getBoolean(R.bool.config_adaptive_alert_vibration_enabled)

    override fun isEnabled(context: Context): Boolean =
        mainVibrationStore.getBoolean(VIBRATE_ON) == true

    override fun storage(context: Context): KeyValueStore = adaptiveVibrationStore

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
        val isChecked = newValue as Boolean
        // Make the new value effective before the preview.
        (preference as TwoStatePreference).isChecked = isChecked
        if (isChecked) {
            preference.context.playVibrationSettingsPreview(VibrationAttributes.USAGE_TOUCH)
        }
        return false
    }

    companion object {
        const val KEY = "adaptive_haptics_v2_enable"
    }
}

/** Stores the adaptive vibration setting and notifies on main vibration switch changes too. */
class AdaptiveVibrationMainSwitchStore(
    context: Context,
    private val mainVibrationStore: KeyValueStore,
    private val preferenceKey: String = AdaptiveVibrationScreen.KEY,
    private val settingsProviderKey: String = AdaptiveVibrationMainSwitchPreference.KEY,
    private val settingsSecureStoreDelegate: SettingsStore = SettingsSecureStore.get(context),
) : AbstractKeyedDataObservable<String>(), KeyedObserver<String>, KeyValueStore {

    // Not in the stock dex (R8 drops it there); KeyValueStore requires it.
    override fun contains(key: String): Boolean = settingsSecureStoreDelegate.contains(key)

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> getDefaultValue(key: String, valueType: Class<T>): T? = false as T

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? =
        settingsSecureStoreDelegate.getValue(key, valueType) ?: getDefaultValue(key, valueType)

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) =
        settingsSecureStoreDelegate.setValue(key, valueType, value)

    override fun onFirstObserverAdded() {
        val executor = HandlerExecutor.main
        mainVibrationStore.addObserver(VIBRATE_ON, this, executor)
        settingsSecureStoreDelegate.addObserver(settingsProviderKey, this, executor)
    }

    override fun onLastObserverRemoved() {
        mainVibrationStore.removeObserver(VIBRATE_ON, this)
        settingsSecureStoreDelegate.removeObserver(settingsProviderKey, this)
    }

    override fun onKeyChanged(key: String, reason: Int) {
        notifyChange(preferenceKey, reason)
    }
}
