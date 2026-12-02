/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.text.TextUtils
import android.widget.CompoundButton
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.display.comfortfilters.ui.viewmodel.ComfortViewModeViewModel

class ComfortViewAmbientAdaptiveSwitchController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), CompoundButton.OnCheckedChangeListener {

    private var comfortViewModeViewModel: ComfortViewModeViewModel? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun isSliceable(): Boolean =
        TextUtils.equals(preferenceKey, CV_AMBIENT_ADAPTIVE_SWITCH_PREF_KEY)

    override fun isPublicSlice(): Boolean = true

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = comfortViewModeViewModel?.isComfortViewEnabled?.value ?: false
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
        comfortViewModeViewModel?.isAmbientAdaptationEnabled?.value ?: false

    override fun setChecked(isChecked: Boolean): Boolean {
        comfortViewModeViewModel?.updateAmbientAdaptation(isChecked)
        return true
    }

    private companion object {
        const val CV_AMBIENT_ADAPTIVE_SWITCH_PREF_KEY = "cv_ambient_adaptive_switch"
        const val TAG = "CVAmbientAdaptiveSwitchController"
    }
}
