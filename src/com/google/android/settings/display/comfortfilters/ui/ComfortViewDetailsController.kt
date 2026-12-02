/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import com.android.settings.core.BasePreferenceController
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings

// comfort_filters_display_settings names this controller ComfortViewDetailsController, as on
// stock, so the XML never instantiates it.
class ComfortFiltersDetailsController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE
}
