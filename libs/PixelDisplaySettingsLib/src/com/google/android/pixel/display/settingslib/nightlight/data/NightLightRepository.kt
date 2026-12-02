/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.data

import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

interface NightLightRepository {
    val nightLightSettingsChanges: Flow<NightLightSettingChange>

    fun isNightLightActivated(): Boolean

    fun setNightLightActivated(activated: Boolean)

    fun getNightLightAutoMode(): Int

    fun setNightLightAutoMode(autoMode: Int)

    fun getNightLightCustomStartTime(): LocalTime

    fun setNightLightCustomStartTime(startTime: LocalTime)

    fun getNightLightCustomEndTime(): LocalTime

    fun setNightLightCustomEndTime(endTime: LocalTime)

    fun getNightLightColorTemperature(): Int

    fun setNightLightColorTemperature(colorTemperature: Int)

    fun getNightLightMaxColorTemperature(): Int

    fun getNightLightMinColorTemperature(): Int
}

sealed class NightLightSettingChange {
    data class Activated(val isActivated: Boolean) : NightLightSettingChange()

    data class AutoModeChanged(val autoMode: Int) : NightLightSettingChange()

    data class CustomStartTimeChanged(val startTime: LocalTime) : NightLightSettingChange()

    data class CustomEndTimeChanged(val endTime: LocalTime) : NightLightSettingChange()

    data class ColorTemperatureChanged(val colorTemperature: Int) : NightLightSettingChange()
}
