/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.domain

import com.google.android.settings.display.comfortfilters.data.NightLightScheduleTemporaryRepo
import java.time.LocalTime

class UpdateTemporaryScheduleStateUseCase(private val repository: NightLightScheduleTemporaryRepo) {
    operator fun invoke(autoMode: Int, startTime: LocalTime, endTime: LocalTime) {
        repository.nightLightAutoMode = autoMode
        repository.startTime = startTime
        repository.endTime = endTime
    }
}
