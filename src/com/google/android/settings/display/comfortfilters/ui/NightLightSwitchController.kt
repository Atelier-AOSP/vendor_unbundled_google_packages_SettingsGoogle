/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.widget.CompoundButton
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.display.comfortfilters.ui.viewmodel.NightLightViewModel

class NightLightSwitchController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), CompoundButton.OnCheckedChangeListener {

    private var nightLightViewModel: NightLightViewModel? = null
    private var preference: Preference? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
        if (isChecked != isChecked()) {
            setChecked(isChecked)
        }
    }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let { updateState(it) }
    }

    override fun isChecked(): Boolean = nightLightViewModel?.isActivated?.value ?: false

    override fun setChecked(isChecked: Boolean): Boolean {
        val viewModel = nightLightViewModel ?: return false
        viewModel.setActivated(isChecked)
        return true
    }

    fun setViewModel(viewModel: NightLightViewModel) {
        nightLightViewModel = viewModel
    }

    private companion object {
        const val NIGHT_LIGHT_SWITCH_PREF_KEY = "night_light_switch"
        const val TAG = "NightLightSwitchController"
    }
}
