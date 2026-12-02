/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.domain

import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewRepository

class UpdateAmbientAdaptationUseCase(private val comfortViewRepository: ComfortViewRepository) {
    operator fun invoke(enabled: Boolean): Boolean =
        comfortViewRepository.updateAmbientAdaptation(if (enabled) 1 else 0)
}
