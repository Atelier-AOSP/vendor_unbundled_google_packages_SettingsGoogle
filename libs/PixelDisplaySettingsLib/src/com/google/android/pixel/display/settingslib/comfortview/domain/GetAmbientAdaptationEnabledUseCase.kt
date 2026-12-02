/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.domain

import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetAmbientAdaptationEnabledUseCase(private val comfortViewRepository: ComfortViewRepository) {
    operator fun invoke(): Flow<Boolean> =
        comfortViewRepository.isAmbientAdaptationEnabled().map { it == 1 }
}
