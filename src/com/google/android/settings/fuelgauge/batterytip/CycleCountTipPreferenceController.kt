/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.widget.BannerMessagePreference
import com.google.android.settings.fuelgauge.Utils

class CycleCountTipPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), LifecycleEventObserver {

    @VisibleForTesting var batteryBroadcastReceiver: BroadcastReceiver? = null

    private lateinit var cycleCountPreference: BannerMessagePreference

    override fun getAvailabilityStatus(): Int =
        if (Utils.isBarrelRequiredDevice(mContext)) {
            AVAILABLE_UNSEARCHABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        cycleCountPreference = screen.findPreference(preferenceKey)!!
        cycleCountPreference.setAttentionLevel(BannerMessagePreference.AttentionLevel.NORMAL)
        cycleCountPreference.isVisible = false
    }

    override fun onStateChanged(owner: LifecycleOwner, event: Lifecycle.Event) {
        if (!Utils.isBarrelRequiredDevice(mContext)) return
        when (event) {
            Lifecycle.Event.ON_CREATE ->
                batteryBroadcastReceiver =
                    object : BroadcastReceiver() {
                        override fun onReceive(context: Context, intent: Intent) {
                            updatePreference(intent)
                        }
                    }
            Lifecycle.Event.ON_START ->
                batteryBroadcastReceiver?.let {
                    mContext.registerReceiver(it, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                }
            Lifecycle.Event.ON_STOP ->
                batteryBroadcastReceiver?.let { mContext.unregisterReceiver(it) }
            else -> {}
        }
    }

    private fun updatePreference(intent: Intent) {
        val cycleCount = getCycleCount(intent)
        val showTip = shouldShowCycleCountTip(intent, cycleCount)
        Log.d(TAG, "shouldShowCycleCountTip: $showTip")
        if (showTip) {
            cycleCountPreference.summary = convertCycleCountToString(cycleCount)
        }
        cycleCountPreference.isVisible = showTip
    }

    private fun shouldShowCycleCountTip(intent: Intent, cycleCount: Int): Boolean {
        if (cycleCount < CYCLE_COUNT_THRESHOLD) return false
        val healthStatus =
            intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        Log.d(TAG, "healthStatus: $healthStatus")
        return healthStatus == BATTERY_HEALTH_FAIR ||
            healthStatus == BatteryManager.BATTERY_HEALTH_DEAD
    }

    private fun getCycleCount(intent: Intent): Int {
        val cycleCount =
            intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, CYCLE_COUNT_UNAVAILABLE)
        Log.d(TAG, "cycleCount: $cycleCount")
        return cycleCount
    }

    private fun convertCycleCountToString(cycleCount: Int): CharSequence =
        if (cycleCount == CYCLE_COUNT_UNAVAILABLE) {
            mContext.getText(R.string.battery_cycle_count_not_available)
        } else {
            cycleCount.toString()
        }

    companion object {
        const val BATTERY_HEALTH_FAIR = 8
        const val CYCLE_COUNT_THRESHOLD = 375
        private const val CYCLE_COUNT_UNAVAILABLE = -1
        private const val REQUIRED_DEVICE = "bluejay"
        private const val TAG = "CycleCountTipPreferenceController"
    }
}
