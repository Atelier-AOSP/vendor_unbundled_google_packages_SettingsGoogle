/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.util.Log;

import com.android.settings.fuelgauge.BatteryUtils;
import com.android.settings.fuelgauge.batterytip.detectors.BatteryTipDetector;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;

/** Detects a battery that should be replaced on devices with the battery recall (bluejay). */
public class BatteryReplacementDetector implements BatteryTipDetector {
    private static final String TAG = "BatteryReplacementDetector";

    private final Context mContext;

    public BatteryReplacementDetector(Context context) {
        mContext = context;
    }

    @Override
    public BatteryTip detect() {
        Intent batteryIntent = BatteryUtils.getBatteryIntent(mContext);
        if (batteryIntent == null) {
            return new BatteryReplacementTip(
                    BatteryTip.StateType.INVISIBLE, BatteryManager.BATTERY_HEALTH_UNKNOWN);
        }
        int health =
                batteryIntent.getIntExtra(
                        BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
        int cycleCount = batteryIntent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, 0);
        Log.d(
                TAG,
                String.format(
                        "detect() - battery health: %d, cycle count: %d", health, cycleCount));
        boolean needsReplacement =
                health == BatteryManager.BATTERY_HEALTH_DEAD
                        || (health == CycleCountTipPreferenceController.BATTERY_HEALTH_FAIR
                                && cycleCount
                                        >= CycleCountTipPreferenceController.CYCLE_COUNT_THRESHOLD);
        return new BatteryReplacementTip(
                needsReplacement ? BatteryTip.StateType.NEW : BatteryTip.StateType.INVISIBLE,
                health);
    }
}
