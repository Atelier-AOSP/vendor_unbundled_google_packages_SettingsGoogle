/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.content.Context
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.widget.IllustrationPreference
import com.google.android.settings.R

class AdaptiveVibrationIllustrationPreference : PreferenceMetadata, PreferenceBinding {

    override val key: String
        get() = "adaptive_vibration_illustration"

    override val purpose: Int
        get() = R.string.adaptive_vibration_illustration_purpose

    override val indexable: Boolean
        get() = false

    override fun tags(context: Context): Array<String> = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): IllustrationPreference =
        IllustrationPreference(context).apply {
            isSelectable = false
            setLottieAnimationResId(R.raw.lottie_adaptive_vibration)
            applyDynamicColor()
        }
}
