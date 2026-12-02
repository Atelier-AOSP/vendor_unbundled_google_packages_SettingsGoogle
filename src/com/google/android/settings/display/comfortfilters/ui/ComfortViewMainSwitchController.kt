/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.text.TextUtils
import android.widget.CompoundButton
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settings.widget.SettingsMainSwitchPreference
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.display.comfortfilters.ui.viewmodel.ComfortViewModeViewModel

class ComfortViewMainSwitchController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), CompoundButton.OnCheckedChangeListener {

    private var comfortViewModeViewModel: ComfortViewModeViewModel? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun isSliceable(): Boolean = TextUtils.equals(preferenceKey, CV_MAIN_SWITCH_PREF_KEY)

    override fun isPublicSlice(): Boolean = true

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        (screen.findPreference<Preference>(preferenceKey) as? SettingsMainSwitchPreference)?.let {
            it.addOnSwitchChangeListener(this)
            it.isChecked = isChecked
        }
    }

    override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
        if (isChecked != isChecked()) {
            setChecked(isChecked)
        }
    }

    fun setViewModel(viewModel: ComfortViewModeViewModel) {
        comfortViewModeViewModel = viewModel
    }

    override fun isChecked(): Boolean =
        comfortViewModeViewModel?.isComfortViewEnabled?.value ?: false

    override fun setChecked(isChecked: Boolean): Boolean {
        comfortViewModeViewModel?.updateComfortViewEnabled(isChecked)
        return true
    }

    private companion object {
        const val CV_MAIN_SWITCH_PREF_KEY = "cv_main_switch"
        const val TAG = "CVMainSwitchController"
    }
}
