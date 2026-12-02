/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository
import java.time.LocalTime

class UpdateNightLightCustomEndTimeUseCase(private val repository: NightLightRepository) {
    operator fun invoke(endTime: LocalTime) {
        repository.setNightLightCustomEndTime(endTime)
    }
}
