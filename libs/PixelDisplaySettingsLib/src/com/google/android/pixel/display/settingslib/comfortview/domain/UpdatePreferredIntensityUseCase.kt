/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.domain

import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewRepository

class UpdatePreferredIntensityUseCase(private val comfortViewRepository: ComfortViewRepository) {
    operator fun invoke(intensity: Float): Boolean =
        if (isValidIntensityValue(intensity)) {
            comfortViewRepository.updatePreferredIntensity(intensity)
        } else {
            false
        }

    private fun isValidIntensityValue(intensity: Float): Boolean = intensity in 0f..1f
}
