/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.sound

import android.content.Context
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.google.android.settings.R

class SoundPatternsCategoryController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen?) {
        super.displayPreference(screen)
        val category = screen?.findPreference<PreferenceCategory>(preferenceKey)
        if (
            mContext.resources.getBoolean(
                com.android.internal.R.bool.config_ringtoneVibrationSettingsSupported
            ) && category != null
        ) {
            category.setTitle(R.string.sound_vibration_patterns_category_title)
        }
    }
}
