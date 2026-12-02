/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification

import android.content.Context
import com.google.android.settings.tips.TipsButtonPreferenceController

/** Pixel Tips button on the Spatial audio page. */
class SpatialAudioTipsButtonPreferenceController(context: Context, preferenceKey: String) :
    TipsButtonPreferenceController(context, preferenceKey, SPATIAL_AUDIO_TIP_ID) {

    private companion object {
        const val SPATIAL_AUDIO_TIP_ID = "tips_spatial_audio"
    }
}
