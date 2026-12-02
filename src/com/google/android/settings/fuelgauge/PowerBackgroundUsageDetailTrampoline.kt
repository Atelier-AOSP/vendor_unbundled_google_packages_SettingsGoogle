/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge

import android.app.settings.SettingsEnums
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.android.settings.SettingsActivity.EXTRA_FRAGMENT_ARG_KEY
import com.android.settings.core.SubSettingLauncher
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail.EXTRA_LAUNCH_SOURCE
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail.EXTRA_PACKAGE_NAME
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail.EXTRA_UID
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail.LaunchSourceType

/** Opens the background usage page of an app from an intent. */
class PowerBackgroundUsageDetailTrampoline : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            launchPage()
        } finally {
            finish()
        }
    }

    private fun launchPage() {
        val extras = intent.extras ?: return
        val packageName = extras.getString(EXTRA_PACKAGE_NAME)
        val uid = extras.getInt(EXTRA_UID, INVALID_UID)
        val fragmentArgKey = extras.getString(EXTRA_FRAGMENT_ARG_KEY)
        if (packageName == null || uid == INVALID_UID) {
            Log.w(TAG, "launchPage() failed! packageName: $packageName, uid: $uid")
            return
        }
        val args =
            Bundle(3).apply {
                putString(EXTRA_PACKAGE_NAME, packageName)
                putInt(EXTRA_UID, uid)
                putString(EXTRA_LAUNCH_SOURCE, LaunchSourceType.INTENT.name)
                fragmentArgKey?.let { putString(EXTRA_FRAGMENT_ARG_KEY, it) }
            }
        SubSettingLauncher(this)
            .setDestination(PowerBackgroundUsageDetail::class.java.name)
            .setArguments(args)
            .setSourceMetricsCategory(SettingsEnums.FUELGAUGE_POWER_USAGE_MANAGE_BACKGROUND)
            .launch()
    }

    companion object {
        private const val TAG = "PowerBackgroundUsageDetailTrampoline"
        private const val INVALID_UID = -1
    }
}
