/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository
import com.google.android.pixel.display.settingslib.nightlight.data.NightLightSettingChange
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetNightLightEventsUseCase(private val repository: NightLightRepository) {
    private val minColorTemperature = repository.getNightLightMinColorTemperature()
    private val maxColorTemperature = repository.getNightLightMaxColorTemperature()
    private val range = (maxColorTemperature - minColorTemperature).toFloat()
    private val minIntensity = 0f
    private val maxIntensity = 1f
    private val defaultIntensity = 0.5f

    operator fun invoke(): Flow<NightLightEvent> =
        repository.nightLightSettingsChanges.map { change ->
            when (change) {
                is NightLightSettingChange.Activated ->
                    NightLightEvent.Activated(change.isActivated)
                is NightLightSettingChange.AutoModeChanged ->
                    NightLightEvent.AutoMode(change.autoMode)
                is NightLightSettingChange.CustomStartTimeChanged ->
                    NightLightEvent.CustomStartTime(change.startTime)
                is NightLightSettingChange.CustomEndTimeChanged ->
                    NightLightEvent.CustomEndTime(change.endTime)
                is NightLightSettingChange.ColorTemperatureChanged ->
                    NightLightEvent.ColorTemperatureIntensity(
                        getColorTemperatureIntensity(change.colorTemperature)
                    )
            }
        }

    private fun getColorTemperatureIntensity(colorTemperature: Int): Float {
        if (range <= 0f) {
            return defaultIntensity
        }
        val intensity = (maxColorTemperature - colorTemperature) / range
        return (intensity * maxIntensity).coerceIn(minIntensity, maxIntensity)
    }
}

sealed class NightLightEvent {
    data class Activated(val isActivated: Boolean) : NightLightEvent()

    data class AutoMode(val autoMode: Int) : NightLightEvent()

    data class CustomStartTime(val startTime: LocalTime) : NightLightEvent()

    data class CustomEndTime(val endTime: LocalTime) : NightLightEvent()

    data class ColorTemperatureIntensity(val colorTemperatureIntensity: Float) : NightLightEvent()
}
