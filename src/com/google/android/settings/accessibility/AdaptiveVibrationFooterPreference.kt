/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.content.Context
import com.android.settings.widget.FooterPreferenceBinding
import com.android.settings.widget.FooterPreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.widget.FooterPreference
import com.google.android.settings.R

class AdaptiveVibrationFooterPreference : FooterPreferenceMetadata, FooterPreferenceBinding {

    override val key: String
        get() = "adaptive_vibration_footer"

    override val purpose: Int
        get() = R.string.adaptive_vibration_footer_purpose

    override val title: Int
        get() = R.string.adaptive_vibration_footer

    override fun tags(context: Context): Array<String> = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): FooterPreference =
        FooterPreference(context).apply {
            contentDescription =
                context.getString(
                    R.string.help_footer_content_description,
                    context.getString(R.string.adaptive_vibration_title),
                    context.getString(R.string.adaptive_vibration_footer),
                )
        }
}
