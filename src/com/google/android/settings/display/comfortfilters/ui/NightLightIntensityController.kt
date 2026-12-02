/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.SliderPreferenceController
import com.android.settingslib.widget.SliderPreference
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.display.comfortfilters.ui.viewmodel.NightLightViewModel

class NightLightIntensityController(context: Context, preferenceKey: String) :
    SliderPreferenceController(context, preferenceKey) {

    private var nightLightViewModel: NightLightViewModel? = null
    private var preference: SliderPreference? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let {
            it.setUpdatesContinuously(true)
            it.max = max
            it.min = min
            it.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS)
        }
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = isSliderActive()
    }

    private fun isSliderActive(): Boolean = nightLightViewModel?.isActivated?.value ?: false

    override fun getSliderPosition(): Int =
        ((nightLightViewModel?.colorTemperatureIntensity?.value ?: DEFAULT_INTENSITY) * SLIDER_MAX)
            .coerceIn(SLIDER_MIN, SLIDER_MAX)
            .toInt()

    override fun setSliderPosition(position: Int): Boolean {
        val intensity = (position / SLIDER_MAX).coerceIn(SLIDER_MIN, MAX_INTENSITY)
        nightLightViewModel?.setColorTemperature(intensity)
        return true
    }

    override fun getMax(): Int = SLIDER_SCALE_FACTOR

    override fun getMin(): Int = SLIDER_MIN.toInt()

    fun setViewModel(viewModel: NightLightViewModel) {
        nightLightViewModel = viewModel
    }

    private companion object {
        const val SLIDER_DEFAULT = 500f
        const val SLIDER_MAX = 1000f
        const val SLIDER_MIN = 0f
        const val SLIDER_SCALE_FACTOR = 1000
        const val TAG = "NightLightIntensityController"
        const val MAX_INTENSITY = 1f
        const val DEFAULT_INTENSITY = 0.5f
    }
}
