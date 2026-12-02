/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.domain

import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepository

class UpdateNightLightActivatedUseCase(private val repository: NightLightRepository) {
    operator fun invoke(activated: Boolean) {
        repository.setNightLightActivated(activated)
    }
}
