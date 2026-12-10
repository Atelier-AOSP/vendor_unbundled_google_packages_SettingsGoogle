/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import com.android.settings.R as AR
import com.android.settings.core.PreferenceScreenMixin
import com.android.settings.utils.makeLaunchIntent
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceHierarchy
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.preferenceHierarchy
import com.android.settingslib.metadata.preferencesapi.Stability
import com.google.android.settings.R
import kotlinx.coroutines.CoroutineScope

class TouchSensitivityScreen : PreferenceScreenMixin, PreferenceAvailabilityProvider {

    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.touch_sensitivity_settings_page_purpose

    override val title: Int
        get() = R.string.touch_sensitivity_settings_title

    override val summary: Int
        get() = R.string.touch_sensitivity_settings_summary

    override val keywords: Int
        get() = R.string.keywords_touch_sensitivity_settings

    override val highlightMenuKey: Int
        get() = AR.string.menu_key_display

    override val availabilityDescription: String =
        "The device must support showing the touch sensitivity settings."

    override val indexable: Boolean
        get() = true

    override fun getMetricsCategory(): Int = SettingsEnums.TOUCH_SENSITIVITY_SETTINGS

    override fun isFlagEnabled(context: Context): Boolean = true

    override fun fragmentClass() = TouchSensitivitySettings::class.java

    override fun getLaunchIntent(context: Context, metadata: PreferenceMetadata?): Intent =
        makeLaunchIntent(context, TouchSensitivitySettingsActivity::class.java, metadata?.key)

    override fun getAvailabilityStability(): Stability =
        Stability.STABLE_UNTIL_APK_UPDATE

    override fun isAvailable(context: Context): Boolean =
        context.resources.getBoolean(R.bool.config_show_touch_sensitivity)

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        preferenceHierarchy(context) {
            +TouchSensitivityTopIntroPreference()
            +TouchSensitivityIllustrationPreference()
            +AdaptiveTouchSensitivitySwitchPreference()
            +TouchSensitivitySwitchPreference()
        }

    companion object {
        const val KEY = "touch_sensitivity_settings_page"
    }
}
