/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.domain

import com.google.android.settings.display.comfortfilters.data.NightLightScheduleTemporaryRepo
import java.time.LocalTime

class GetTemporaryScheduleStateUseCase(private val repository: NightLightScheduleTemporaryRepo) {
    operator fun invoke(): TemporaryScheduleState =
        TemporaryScheduleState(
            repository.nightLightAutoMode,
            repository.startTime,
            repository.endTime,
        )
}

data class TemporaryScheduleState(
    val autoMode: Int,
    val startTime: LocalTime,
    val endTime: LocalTime,
)
