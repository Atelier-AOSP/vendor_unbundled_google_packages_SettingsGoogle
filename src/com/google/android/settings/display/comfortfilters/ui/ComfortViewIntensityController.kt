/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.text.TextUtils
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.SliderPreferenceController
import com.android.settingslib.widget.SliderPreference
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.display.comfortfilters.ui.viewmodel.ComfortViewModeViewModel

class ComfortViewIntensityController(context: Context, preferenceKey: String) :
    SliderPreferenceController(context, preferenceKey) {

    private var comfortViewModeViewModel: ComfortViewModeViewModel? = null

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun isSliceable(): Boolean = TextUtils.equals(preferenceKey, CV_INTENSITY_PREF_KEY)

    override fun isPublicSlice(): Boolean = true

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        (screen.findPreference<Preference>(preferenceKey) as? SliderPreference)?.let {
            it.setUpdatesContinuously(true)
            it.max = max
            it.min = min
        }
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = isSliderEnabled()
    }

    override fun getSliderPosition(): Int = getSliderPositionFromPreferredIntensity()

    override fun setSliderPosition(position: Int): Boolean {
        comfortViewModeViewModel?.updatePreferredIntensity(getIntensityFromSliderPosition(position))
        return true
    }

    override fun getMax(): Int = SLIDER_MAX.toInt()

    override fun getMin(): Int = SLIDER_MIN.toInt()

    fun setViewModel(viewModel: ComfortViewModeViewModel) {
        comfortViewModeViewModel = viewModel
    }

    private fun getSliderPositionFromPreferredIntensity(): Int =
        getSliderPositionFromIntensity(
            comfortViewModeViewModel?.preferredIntensity?.value ?: DEFAULT_INTENSITY
        )

    private fun getSliderPositionFromIntensity(intensity: Float): Int =
        ((intensity - MIN_INTENSITY) * SLIDER_SCALE_FACTOR).coerceIn(SLIDER_MIN, SLIDER_MAX).toInt()

    private fun getIntensityFromSliderPosition(position: Int): Float =
        (position / SLIDER_SCALE_FACTOR + MIN_INTENSITY).coerceIn(MIN_INTENSITY, MAX_INTENSITY)

    private fun isSliderEnabled(): Boolean {
        val isComfortViewEnabled = comfortViewModeViewModel?.isComfortViewEnabled?.value ?: false
        val isAmbientAdaptationEnabled =
            comfortViewModeViewModel?.isAmbientAdaptationEnabled?.value ?: false
        return isComfortViewEnabled && !isAmbientAdaptationEnabled
    }

    private companion object {
        const val CV_INTENSITY_PREF_KEY = "cv_intensity"
        const val DEFAULT_SLIDER_POSITION = 500f
        const val SLIDER_MAX = 1000f
        const val SLIDER_MIN = 0f
        const val SLIDER_SCALE_FACTOR = 1000f
        const val MIN_INTENSITY = 0f
        const val MAX_INTENSITY = 1f
        const val DEFAULT_INTENSITY = 0.5f
    }
}
