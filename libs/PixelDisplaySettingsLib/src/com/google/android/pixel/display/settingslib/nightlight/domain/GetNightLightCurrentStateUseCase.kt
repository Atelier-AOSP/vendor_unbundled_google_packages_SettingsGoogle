/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository
import java.time.LocalTime

class GetNightLightCurrentStateUseCase(private val repository: NightLightRepository) {
    private val minIntensity = 0f
    private val maxIntensity = 1f
    private val defaultIntensity = 0.5f

    operator fun invoke(): NightLightCurrentState =
        NightLightCurrentState(
            isActivated = repository.isNightLightActivated(),
            autoMode = repository.getNightLightAutoMode(),
            customStartTime = repository.getNightLightCustomStartTime(),
            customEndTime = repository.getNightLightCustomEndTime(),
            colorTemperatureIntensity =
                getColorTemperatureIntensity(repository.getNightLightColorTemperature()),
        )

    private fun getColorTemperatureIntensity(colorTemperature: Int): Float {
        val minColorTemperature = repository.getNightLightMinColorTemperature()
        val maxColorTemperature = repository.getNightLightMaxColorTemperature()
        val range = (maxColorTemperature - minColorTemperature).toFloat()
        if (range <= 0f) {
            return defaultIntensity
        }
        val intensity = (maxColorTemperature - colorTemperature) / range
        return (intensity * maxIntensity).coerceIn(minIntensity, maxIntensity)
    }
}

data class NightLightCurrentState(
    val isActivated: Boolean,
    val autoMode: Int,
    val customStartTime: LocalTime,
    val customEndTime: LocalTime,
    val colorTemperatureIntensity: Float,
)
