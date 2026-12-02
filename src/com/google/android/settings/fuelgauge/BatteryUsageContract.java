/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

/** Columns of the battery usage state served by {@link BatteryUsageContentProvider}. */
abstract class BatteryUsageContract {
    static final String[] KEYS_BATTERY_USAGE_STATE = {
        "userId", "packageName", "percentage", "foregroundElapsedTime", "backgroundElapsedTime"
    };
}
