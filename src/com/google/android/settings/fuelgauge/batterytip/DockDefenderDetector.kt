/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip

import android.content.Context
import com.android.settings.fuelgauge.BatteryInfo
import com.android.settings.fuelgauge.BatteryUtils
import com.android.settings.fuelgauge.batterytip.detectors.BatteryTipDetector
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip

/** Detects the dock defender mode on Pixel Tablet. */
class DockDefenderDetector(private val context: Context, private val batteryInfo: BatteryInfo) :
    BatteryTipDetector {

    override fun detect(): BatteryTip {
        val mode = BatteryUtils.getCurrentDockDefenderMode(context, batteryInfo)
        return DockDefenderTip(
            if (mode != BatteryUtils.DockDefenderMode.DISABLED) {
                BatteryTip.StateType.NEW
            } else {
                BatteryTip.StateType.INVISIBLE
            },
            mode,
        )
    }
}
