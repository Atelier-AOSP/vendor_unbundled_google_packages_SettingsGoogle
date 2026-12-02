/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.content.Context;
import android.os.PowerManager;

import com.android.settings.fuelgauge.BatteryInfo;
import com.android.settings.fuelgauge.batterytip.BatteryTipPolicy;
import com.android.settings.fuelgauge.batterytip.detectors.BatteryTipDetector;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;

/** Detects a low battery, like AOSP's, but creates the Google {@link LowBatteryTip}. */
public class LowBatteryDetector implements BatteryTipDetector {
    private final BatteryInfo mBatteryInfo;
    private final BatteryTipPolicy mBatteryTipPolicy;
    private final boolean mIsPowerSaveMode;
    private final int mWarningLevel;

    public LowBatteryDetector(
            Context context, BatteryTipPolicy batteryTipPolicy, BatteryInfo batteryInfo) {
        mBatteryTipPolicy = batteryTipPolicy;
        mBatteryInfo = batteryInfo;
        mWarningLevel =
                context.getResources()
                        .getInteger(com.android.internal.R.integer.config_lowBatteryWarningLevel);
        mIsPowerSaveMode = context.getSystemService(PowerManager.class).isPowerSaveMode();
    }

    @Override
    public BatteryTip detect() {
        final boolean lowBattery = mBatteryInfo.batteryLevel <= mWarningLevel;
        final boolean lowBatteryEnabled = mBatteryTipPolicy.lowBatteryEnabled && !mIsPowerSaveMode;
        final boolean dischargingLowBatteryState =
                mBatteryTipPolicy.testLowBatteryTip || (mBatteryInfo.discharging && lowBattery);
        final int state =
                lowBatteryEnabled && dischargingLowBatteryState
                        ? BatteryTip.StateType.NEW
                        : BatteryTip.StateType.INVISIBLE;
        return new LowBatteryTip(state, mIsPowerSaveMode);
    }
}
