/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.domain

import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetPreferredIntensityUseCase(private val comfortViewRepository: ComfortViewRepository) {
    operator fun invoke(): Flow<Float> =
        comfortViewRepository.getPreferredIntensity().map {
            if (isValidIntensityValue(it)) it else 0.5f
        }

    private fun isValidIntensityValue(intensity: Float): Boolean = intensity in 0f..1f
}
