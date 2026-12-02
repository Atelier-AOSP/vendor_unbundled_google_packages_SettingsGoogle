/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.data

import java.time.LocalTime

interface NightLightScheduleTemporaryRepo {
    var nightLightAutoMode: Int
    var startTime: LocalTime
    var endTime: LocalTime
}

data class NightLightScheduleTemporaryRepoImpl(
    override var nightLightAutoMode: Int = 0,
    override var startTime: LocalTime = LocalTime.MIN,
    override var endTime: LocalTime = LocalTime.MIN,
) : NightLightScheduleTemporaryRepo
