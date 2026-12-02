/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.sound

import android.content.Context
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController

class SoundPatternsCategoryController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen?) {
        super.displayPreference(screen)
        // ???: stock finds the category and reads config_ringtoneVibrationSettingsSupported but
        // then changes nothing; the code R8 folded away is unknown.
        screen?.findPreference<PreferenceCategory>(preferenceKey)
        mContext.resources.getBoolean(
            com.android.internal.R.bool.config_ringtoneVibrationSettingsSupported
        )
    }
}
