/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryusage

import android.content.Context
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummaryScreen
import kotlinx.coroutines.CoroutineScope

class PowerUsageSummaryGoogleScreen : PowerUsageSummaryScreen() {

    override fun getPreferenceHierarchy(context: Context, coroutineScope: CoroutineScope) =
        super.getPreferenceHierarchy(context, coroutineScope)
}
