/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository
import java.time.LocalTime

class UpdateNightLightCustomStartTimeUseCase(private val repository: NightLightRepository) {
    operator fun invoke(startTime: LocalTime) {
        repository.setNightLightCustomStartTime(startTime)
    }
}
