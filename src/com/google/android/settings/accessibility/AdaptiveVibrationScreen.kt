/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.app.settings.SettingsEnums
import android.content.Context
import android.provider.Settings.System.VIBRATE_ON
import com.android.settings.R as AR
import com.android.settings.accessibility.VibrationMainSwitchStore
import com.android.settings.core.PreferenceScreenMixin
import com.android.settingslib.datastore.HandlerExecutor
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceHierarchy
import com.android.settingslib.metadata.PreferenceLifecycleContext
import com.android.settingslib.metadata.PreferenceLifecycleProvider
import com.android.settingslib.metadata.PreferenceSummaryProvider
import com.android.settingslib.metadata.preferenceHierarchy
import com.android.settingslib.metadata.preferencesapi.preconditions.PreconditionStability
import com.google.android.settings.R
import kotlinx.coroutines.CoroutineScope

class AdaptiveVibrationScreen(context: Context) :
    PreferenceScreenMixin,
    PreferenceAvailabilityProvider,
    PreferenceSummaryProvider,
    PreferenceLifecycleProvider {

    private val mainVibrationStore = VibrationMainSwitchStore(context)
    private val adaptiveVibrationStore =
        AdaptiveVibrationMainSwitchStore(context, mainVibrationStore)
    private lateinit var keyedObserver: KeyedObserver<String>

    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.adaptive_vibration_settings_purpose

    override val title: Int
        get() = R.string.adaptive_vibration_title

    override val highlightMenuKey: Int
        get() = AR.string.menu_key_accessibility

    override val availabilityDescription: String =
        "The device must support adaptive alert vibration."

    override fun getMetricsCategory(): Int = SettingsEnums.ADAPTIVE_VIBRATION

    override fun isFlagEnabled(context: Context): Boolean = true

    override fun getAvailabilityStability(): PreconditionStability =
        PreconditionStability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context): Boolean =
        context.resources.getBoolean(R.bool.config_adaptive_alert_vibration_enabled)

    override fun isEnabled(context: Context): Boolean = isMainVibrationEnabled()

    override fun getSummary(context: Context): CharSequence =
        context.getString(
            if (isAdaptiveVibrationEnabled() && isMainVibrationEnabled()) {
                R.string.adaptive_vibration_summary_on
            } else {
                R.string.adaptive_vibration_summary_off
            }
        )

    private fun isMainVibrationEnabled(): Boolean = mainVibrationStore.getBoolean(VIBRATE_ON)!!

    private fun isAdaptiveVibrationEnabled(): Boolean =
        adaptiveVibrationStore.getBoolean(AdaptiveVibrationMainSwitchPreference.KEY)!!

    override fun onCreate(context: PreferenceLifecycleContext) {
        if (isEntryPoint(context)) {
            keyedObserver = KeyedObserver { _, _ -> context.notifyPreferenceChange(KEY) }
            adaptiveVibrationStore.addObserver(KEY, keyedObserver, HandlerExecutor.main)
        }
    }

    override fun onDestroy(context: PreferenceLifecycleContext) {
        if (isEntryPoint(context)) {
            adaptiveVibrationStore.removeObserver(KEY, keyedObserver)
        }
    }

    override fun fragmentClass() = AdaptiveVibrationSettings::class.java

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        preferenceHierarchy(context) {
            +AdaptiveVibrationTopIntroPreference()
            +AdaptiveVibrationIllustrationPreference()
            +AdaptiveVibrationMainSwitchPreference(mainVibrationStore, adaptiveVibrationStore)
            +AdaptiveVibrationFooterPreference()
        }

    companion object {
        const val KEY = "adaptive_vibration_settings"
    }
}
