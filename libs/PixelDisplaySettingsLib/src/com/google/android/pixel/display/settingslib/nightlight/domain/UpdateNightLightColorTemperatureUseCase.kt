/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository
import kotlin.math.roundToInt

class UpdateNightLightColorTemperatureUseCase(private val repository: NightLightRepository) {
    operator fun invoke(intensity: Float) {
        val minColorTemperature = repository.getNightLightMinColorTemperature()
        val maxColorTemperature = repository.getNightLightMaxColorTemperature()
        val colorTemperature =
            maxColorTemperature -
                intensity.coerceIn(MIN_INTENSITY, MAX_INTENSITY) *
                    (maxColorTemperature - minColorTemperature)
        repository.setNightLightColorTemperature(
            colorTemperature.roundToInt().coerceIn(minColorTemperature, maxColorTemperature)
        )
    }

    private companion object {
        const val MIN_INTENSITY = 0f
        const val MAX_INTENSITY = 1f
    }
}
