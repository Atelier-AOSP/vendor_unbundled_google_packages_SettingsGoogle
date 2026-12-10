/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.os.Messenger

/** Connection callbacks of [BatteryAdvanceInfoServiceConnector]. */
interface BatteryAdvanceInfoServiceListener {
    fun onServiceConnected(messenger: Messenger)

    fun onServiceDisconnected()
}
