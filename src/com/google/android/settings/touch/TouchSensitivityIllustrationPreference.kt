/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch

import android.content.Context
import androidx.preference.Preference
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.widget.IllustrationPreference
import com.google.android.settings.R

class TouchSensitivityIllustrationPreference : PreferenceMetadata, PreferenceBinding {

    override val key: String
        get() = "touch_sensitivity_illustration"

    override val purpose: Int
        get() = R.string.touch_sensitivity_illustration_purpose

    override val indexable: Boolean
        get() = false

    override fun tags(context: Context): Array<String> = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): IllustrationPreference =
        IllustrationPreference(context).apply {
            setLottieAnimationResId(R.drawable.touch_sensitivity)
        }

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.isSelectable = false
    }
}
