/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.executors

import com.android.settings.appfunctions.CatalystConfig
import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.PerScreenCatalystConfig
import com.android.settings.fuelgauge.batterysaver.BatterySaverSchedulePreferenceController
import com.google.android.settings.accessibility.AdaptiveVibrationScreen
import com.google.android.settings.fuelgauge.batterysaver.AdaptiveBatteryScreen
import com.google.android.settings.fuelgauge.batterysaver.BatterySaverGoogleApiScreen
import com.google.android.settings.fuelgauge.reversecharging.ReverseChargingScreen
import com.google.android.settings.system.lights.LightAnimationsSettingsScreen
import com.google.android.settings.touch.TouchSensitivityScreen
import com.google.android.settings.update.SoftwareUpdateScreen

fun getSettingsGoogleCatalystConfig() =
    CatalystConfig(screenConfigs = getGoogleCatalystScreenConfigs())

private fun getGoogleCatalystScreenConfigs() =
    listOf(
        PerScreenCatalystConfig(
            enabled = true,
            screenKey = AdaptiveBatteryScreen.KEY,
            appFunctionTypes = setOf(DeviceStateAppFunctionType.GET_BATTERY),
        ),
        PerScreenCatalystConfig(
            enabled = true,
            screenKey = BatterySaverSchedulePreferenceController.KEY_BATTERY_SAVER_SCHEDULE,
            appFunctionTypes = setOf(DeviceStateAppFunctionType.GET_BATTERY),
        ),
        PerScreenCatalystConfig(enabled = true, screenKey = AdaptiveVibrationScreen.KEY),
        PerScreenCatalystConfig(
            enabled = true,
            screenKey = ReverseChargingScreen.KEY,
            appFunctionTypes = setOf(DeviceStateAppFunctionType.GET_BATTERY),
        ),
        PerScreenCatalystConfig(enabled = true, screenKey = BatterySaverGoogleApiScreen.KEY),
        PerScreenCatalystConfig(enabled = true, screenKey = SoftwareUpdateScreen.KEY),
        PerScreenCatalystConfig(enabled = true, screenKey = TouchSensitivityScreen.KEY),
        PerScreenCatalystConfig(enabled = true, screenKey = LightAnimationsSettingsScreen.KEY),
    )
