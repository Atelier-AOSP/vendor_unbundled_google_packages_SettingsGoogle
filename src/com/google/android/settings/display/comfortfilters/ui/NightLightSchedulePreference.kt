/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.util.AttributeSet
import androidx.preference.Preference
import com.google.android.settings.R

class NightLightSchedulePreference(context: Context, attrs: AttributeSet?) :
    Preference(context, attrs) {

    init {
        widgetLayoutResource = R.layout.night_light_schedule_preference_arrow_layout
    }
}
