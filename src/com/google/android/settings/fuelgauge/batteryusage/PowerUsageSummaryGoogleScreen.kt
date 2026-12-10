/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryusage

import android.content.Context
import android.content.res.Resources
import com.android.settings.R as AR
import com.android.settings.display.BatteryPercentageSwitchPreference
import com.android.settings.dream.ScreensaverScreen
import com.android.settings.fuelgauge.BatteryHeaderPreference
import com.android.settings.fuelgauge.batteryusage.PowerUsageAdvancedScreen
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummaryScreen
import com.android.settingslib.metadata.PreferenceCategory
import com.android.settingslib.metadata.PreferenceHierarchy
import com.android.settingslib.metadata.preferenceHierarchy
import com.android.settingslib.widget.UntitledPreferenceCategoryMetadata
import com.google.android.settings.R
import kotlinx.coroutines.CoroutineScope

class PowerUsageSummaryGoogleScreen : PowerUsageSummaryScreen() {

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        try {
            // Falls back to the AOSP hierarchy when the Google category strings are missing.
            context.resources.getResourceName(R.string.power_usage_battery_category)
            preferenceHierarchy(context) {
                +BatteryHeaderPreference()
                +PreferenceCategory(
                    key = "power_usage_summary_category",
                    purpose = AR.string.power_usage_summary_category_purpose,
                    title = R.string.power_usage_battery_category,
                ) +=
                    {
                        +PowerUsageAdvancedScreen.KEY
                    }
                +UntitledPreferenceCategoryMetadata(
                    key = "percentage_category",
                    purpose = AR.string.percentage_category_purpose,
                ) +=
                    {
                        +BatteryPercentageSwitchPreference()
                    }
                +PreferenceCategory(
                    key = "power_usage_summary_charging_category",
                    purpose = R.string.power_usage_summary_charging_category_purpose,
                    title = R.string.power_usage_charging_category,
                ) +=
                    {
                        +ScreensaverScreen.KEY
                    }
            }
        } catch (e: Resources.NotFoundException) {
            super.getPreferenceHierarchy(context, coroutineScope)
        } catch (e: NoSuchFieldError) {
            super.getPreferenceHierarchy(context, coroutineScope)
        }
}
