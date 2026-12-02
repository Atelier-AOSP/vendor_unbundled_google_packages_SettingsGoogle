/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.google.android.settings.fuelgauge.powermonitor.PowerMonitorBroadcastReceiver;

public final class BatteryBroadcastReceiver extends BroadcastReceiver {

    private static final String TAG = "BatteryBroadcastReceiver";

    static final String ACTION_ENABLE_POWER_MONITOR_RECEIVER =
            "com.google.android.settings.action.ENABLE_POWER_MONITOR_RECEIVER";
    static final String ACTION_FETCH_BLUETOOTH_BATTERY_DATA =
            "settings.intelligence.battery.action.FETCH_BLUETOOTH_BATTERY_DATA";

    @VisibleForTesting public static boolean sIsDebugMode = Build.IS_USERDEBUG;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        Log.d(TAG, "onReceive:" + intent.getAction());
        if (ACTION_ENABLE_POWER_MONITOR_RECEIVER.equals(intent.getAction())) {
            if (sIsDebugMode) {
                PowerMonitorBroadcastReceiver.enable(context.getApplicationContext());
            }
        } else if (ACTION_FETCH_BLUETOOTH_BATTERY_DATA.equals(intent.getAction())) {
            try {
                BluetoothBatteryMetadataFetcher.returnBluetoothDevices(context, intent);
            } catch (Exception e) {
                Log.e(TAG, "returnBluetoothDevices() error", e);
            }
        }
    }
}
