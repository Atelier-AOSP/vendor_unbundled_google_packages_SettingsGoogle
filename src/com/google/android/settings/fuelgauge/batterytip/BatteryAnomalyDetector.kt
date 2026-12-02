/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip

import android.content.Context
import android.util.Log
import com.android.settings.fuelgauge.batterytip.detectors.BatteryTipDetector
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip
import com.android.settings.fuelgauge.batteryusage.DetectRequestSourceType
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyEvent
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyEventList
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyType
import com.google.android.settings.fuelgauge.AnomalyDetectionUtils

/** Shows the highest scored battery tip anomaly that Turbo detects. */
class BatteryAnomalyDetector(private val context: Context) : BatteryTipDetector {

    override fun detect(): BatteryTip {
        val batteryTipAnomaly =
            getBatteryTipAnomaly(
                AnomalyDetectionUtils.detectPowerAnomaly(
                    context,
                    0.0,
                    DetectRequestSourceType.TYPE_BATTERY_UI,
                    false,
                )
            )
        Log.d(TAG, "detect: batteryTipAnomaly=$batteryTipAnomaly")
        return createBatteryTip(batteryTipAnomaly)
    }

    fun getBatteryTipAnomaly(powerAnomalyEventList: PowerAnomalyEventList?): PowerAnomalyEvent? =
        powerAnomalyEventList
            ?.powerAnomalyEventsList
            ?.filter { it.type == PowerAnomalyType.TYPE_BATTERY_TIP && it.hasBatteryTipInfo() }
            ?.maxByOrNull { it.score }

    fun createBatteryTip(powerAnomalyEvent: PowerAnomalyEvent?): BatteryTip =
        BatteryAnomalyTip(
            if (powerAnomalyEvent != null) {
                BatteryTip.StateType.NEW
            } else {
                BatteryTip.StateType.INVISIBLE
            },
            powerAnomalyEvent,
        )

    companion object {
        private const val TAG = "BatteryAnomalyDetector"
    }
}
