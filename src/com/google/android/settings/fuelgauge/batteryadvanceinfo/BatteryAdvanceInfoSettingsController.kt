/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.app.settings.SettingsEnums
import android.content.Context
import android.provider.Settings
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory
import com.android.settingslib.widget.MainSwitchPreference

/** Main switch of [BatteryAdvanceInfoSettings], backed by battery_advance_info_enabled. */
class BatteryAdvanceInfoSettingsController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    private var preference: MainSwitchPreference? = null

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.isChecked = isChecked
    }

    override fun isChecked(): Boolean =
        Settings.Global.getInt(
            mContext.contentResolver,
            Settings.Global.BATTERY_ADVANCE_INFO_SETTINGS_ENABLED,
            ENABLED,
        ) == ENABLED

    override fun setChecked(isChecked: Boolean): Boolean {
        val value = if (isChecked) ENABLED else DISABLED
        Settings.Global.putInt(
            mContext.contentResolver,
            Settings.Global.BATTERY_ADVANCE_INFO_SETTINGS_ENABLED,
            value,
        )
        featureFactory.metricsFeatureProvider.action(
            mContext,
            SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_SETTINGS,
            value,
        )
        return true
    }

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_battery

    private companion object {
        const val ENABLED = 1
        const val DISABLED = 0
    }
}
