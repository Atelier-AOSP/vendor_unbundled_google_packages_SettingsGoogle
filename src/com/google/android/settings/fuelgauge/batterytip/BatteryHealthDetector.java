/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.content.Context;
import android.os.BatteryManager;
import android.util.Log;

import com.android.settings.fuelgauge.BatteryUtils;
import com.android.settings.fuelgauge.batterytip.detectors.BatteryTipDetector;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;

/** Detects a reduced or unknown battery health. */
public class BatteryHealthDetector implements BatteryTipDetector {
    private static final String TAG = "BatteryHealthDetector";

    private final Context mContext;

    public BatteryHealthDetector(Context context) {
        mContext = context;
    }

    @Override
    public BatteryTip detect() {
        int healthStatus =
                BatteryUtils.getBatteryIntent(mContext)
                        .getIntExtra(
                                BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
        int state =
                healthStatus == BatteryManager.BATTERY_HEALTH_DEAD
                                || healthStatus == BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE
                        ? BatteryTip.StateType.NEW
                        : BatteryTip.StateType.INVISIBLE;
        Log.d(TAG, "detect() - battery health status: " + healthStatus);
        return new BatteryHealthTip(state, healthStatus);
    }
}
