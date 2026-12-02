/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.content.Context
import com.android.settings.accessibility.VibrationIntensityScreen
import com.android.settingslib.metadata.PreferenceHierarchy
import kotlinx.coroutines.CoroutineScope

/** Adds the Adaptive vibration entry to the notification and alarm vibration group. */
class VibrationIntensityGoogleScreen : VibrationIntensityScreen() {

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        super.getPreferenceHierarchy(context, coroutineScope).apply {
            onGroup("vibration_category_notification_alarm") { +AdaptiveVibrationScreen.KEY }
        }
}
