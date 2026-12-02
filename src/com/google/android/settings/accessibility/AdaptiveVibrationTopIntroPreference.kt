/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.content.Context
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.widget.TopIntroPreference
import com.google.android.settings.R

class AdaptiveVibrationTopIntroPreference : PreferenceMetadata, PreferenceBinding {

    override val key: String
        get() = "adaptive_vibration_top_intro"

    override val purpose: Int
        get() = R.string.adaptive_vibration_top_intro_purpose

    override val title: Int
        get() = R.string.adaptive_vibration_settings_summary

    override val indexable: Boolean
        get() = false

    override fun tags(context: Context): Array<String> = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): TopIntroPreference = TopIntroPreference(context)
}
