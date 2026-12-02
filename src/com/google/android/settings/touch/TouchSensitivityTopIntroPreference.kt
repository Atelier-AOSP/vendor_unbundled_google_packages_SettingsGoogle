/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch

import android.content.Context
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.widget.TopIntroPreference
import com.google.android.settings.R

class TouchSensitivityTopIntroPreference : PreferenceMetadata, PreferenceBinding {

    override val key: String
        get() = "touch_sensitivity_settings_top_intro"

    override val purpose: Int
        get() = R.string.touch_sensitivity_settings_top_intro_purpose

    override val title: Int
        get() = R.string.touch_sensitivity_settings_summary

    override val indexable: Boolean
        get() = false

    override fun tags(context: Context): Array<String> = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): TopIntroPreference = TopIntroPreference(context)
}
