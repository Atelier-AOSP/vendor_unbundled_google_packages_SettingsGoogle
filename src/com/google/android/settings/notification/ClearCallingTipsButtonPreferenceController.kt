/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification

import android.content.Context
import androidx.preference.PreferenceScreen
import com.android.settingslib.widget.ButtonPreference
import com.google.android.settings.tips.TipsButtonPreferenceController

/** Pixel Tips button at the bottom of the Clear Calling page. */
class ClearCallingTipsButtonPreferenceController(context: Context, preferenceKey: String) :
    TipsButtonPreferenceController(context, preferenceKey, CLEAR_CALLING_TIP_ID) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        screen.findPreference<ButtonPreference>(preferenceKey)?.order = Int.MAX_VALUE
    }

    companion object {
        const val CLEAR_CALLING_TIP_ID = "tips_clear_calling"
    }
}
