/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import com.android.settings.fuelgauge.BatteryOptimizationActionLogUtils;
import com.android.settings.fuelgauge.BatteryOptimizeHistoricalLogEntry.Action;
import com.android.settings.fuelgauge.BatteryOptimizeUtils;
import com.android.settings.fuelgauge.batteryusage.AppOptModeSharedPreferencesUtils;
import com.android.settingslib.fuelgauge.PowerAllowlistBackend;

import java.util.ArrayList;
import java.util.List;

/** Reads and updates app battery optimization modes for {@link CommandContentProvider}. */
abstract class BatteryOptimizationModeUtils {
    private static final String TAG = "BatteryOptimizationModeUtils";

    static final String EXTRA_EXPIRE_TIMES = "expire_times";
    static final String EXTRA_OPTIMIZATION_MODES = "optimization_modes";
    static final String EXTRA_OPTIMIZATION_MODES_IS_MUTABLE = "optimization_modes_is_mutable";
    static final String EXTRA_OPTIMIZATION_MODES_UPDATE_BY_TIPS =
            "optimization_modes_update_by_tips";
    static final String EXTRA_PACKAGE_NAMES = "package_names";
    static final String EXTRA_UIDS = "uids";

    public static void updateBatteryOptimizationMode(Context context, Bundle bundle) {
        final ArrayList<Integer> uids = bundle.getIntegerArrayList(EXTRA_UIDS);
        final ArrayList<String> packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES);
        final ArrayList<Integer> optimizationModes =
                bundle.getIntegerArrayList(EXTRA_OPTIMIZATION_MODES);
        final long[] expireTimes = bundle.getLongArray(EXTRA_EXPIRE_TIMES);
        if (uids == null
                || packageNames == null
                || optimizationModes == null
                || expireTimes == null
                || uids.size() != packageNames.size()
                || uids.size() != optimizationModes.size()
                || uids.size() != expireTimes.length) {
            Log.w(TAG, "invalid data in the provided bundle " + bundle);
            return;
        }
        AppOptModeSharedPreferencesUtils.updateAppOptModeExpiration(
                context, uids, packageNames, optimizationModes, expireTimes);
    }

    public static Bundle getBatteryOptimizationMode(Context context, Bundle bundle) {
        final ArrayList<Integer> uids = bundle.getIntegerArrayList(EXTRA_UIDS);
        final ArrayList<String> packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES);
        if (uids == null || packageNames == null || uids.size() != packageNames.size()) {
            Log.w(TAG, "invalid data in the provided bundle " + bundle);
            return Bundle.EMPTY;
        }
        final ArrayList<Integer> optimizationModes = new ArrayList<>(uids.size());
        final boolean[] isMutable = new boolean[uids.size()];
        final boolean[] updatedByTips = new boolean[uids.size()];
        final List<Action> actionLogs =
                BatteryOptimizationActionLogUtils.getBatteryOptimizeActionLogs(
                        context, packageNames);
        PowerAllowlistBackend.getInstance(context).refreshList();
        for (int i = 0; i < uids.size(); i++) {
            final BatteryOptimizeUtils batteryOptimizeUtils =
                    new BatteryOptimizeUtils(context, uids.get(i), packageNames.get(i));
            isMutable[i] = batteryOptimizeUtils.isOptimizeModeMutable();
            final Action action = actionLogs.get(i);
            updatedByTips[i] =
                    action == Action.BATTERY_TIP_APPLY || action == Action.BATTERY_TIP_ACCEPT;
            optimizationModes.add(
                    batteryOptimizeUtils.getAppOptimizationMode(
                            /* refreshList= */ false, /* ignoreUnknownMode= */ false));
        }
        final Bundle result = new Bundle(3);
        result.putIntegerArrayList(EXTRA_OPTIMIZATION_MODES, optimizationModes);
        result.putBooleanArray(EXTRA_OPTIMIZATION_MODES_IS_MUTABLE, isMutable);
        result.putBooleanArray(EXTRA_OPTIMIZATION_MODES_UPDATE_BY_TIPS, updatedByTips);
        return result;
    }
}
