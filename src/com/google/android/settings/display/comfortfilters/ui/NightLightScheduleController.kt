/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.hardware.display.ColorDisplayManager
import android.util.Log
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.R
import com.google.android.settings.display.comfortfilters.ui.viewmodel.NightLightViewModel

class NightLightScheduleController(private val context: Context, private val key: String) :
    BasePreferenceController(context, key) {

    private val colorDisplayManager = context.getSystemService(ColorDisplayManager::class.java)
    private var hostFragment: Fragment? = null
    private var nightLightViewModel: NightLightViewModel? = null
    private var preference: Preference? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun getSummary(): CharSequence = getNightLightScheduleSummary()

    fun setHostFragment(fragment: Fragment) {
        hostFragment = fragment
    }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let { updateState(it) }
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.summary = summary
    }

    fun setViewModel(viewModel: NightLightViewModel) {
        nightLightViewModel = viewModel
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preference.key != preferenceKey) {
            return false
        }
        hostFragment?.let { showScheduleDialog(it) }
        return true
    }

    fun showScheduleDialog(fragment: Fragment) {
        NightLightScheduleDialog.show(fragment)
    }

    private fun getNightLightScheduleSummary(): String {
        val autoMode =
            nightLightViewModel?.autoMode?.value ?: ColorDisplayManager.AUTO_MODE_DISABLED
        val summary =
            when (autoMode) {
                ColorDisplayManager.AUTO_MODE_DISABLED ->
                    context.getString(R.string.night_light_shedule_summary_none)
                ColorDisplayManager.AUTO_MODE_CUSTOM_TIME ->
                    context.getString(R.string.night_light_shedule_summary_custom)
                ColorDisplayManager.AUTO_MODE_TWILIGHT ->
                    context.getString(R.string.night_light_shedule_summary_sunset_to_sunrise)
                else -> ""
            }
        if (summary.isEmpty()) {
            Log.e(TAG, "nightLightMode is wrong: $autoMode")
        }
        return summary
    }

    private companion object {
        const val TAG = "NightLightScheduleController"
    }
}
