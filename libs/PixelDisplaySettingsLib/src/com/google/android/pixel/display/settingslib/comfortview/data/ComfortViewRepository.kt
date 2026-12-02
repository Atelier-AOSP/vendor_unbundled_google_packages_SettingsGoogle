/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.data

import kotlinx.coroutines.flow.Flow

interface ComfortViewRepository {
    fun getComfortViewEnabledSetting(): Flow<Int>

    fun updateComfortViewEnabled(enabled: Int): Boolean

    fun updateAmbientAdaptation(enabled: Int): Boolean

    fun isAmbientAdaptationEnabled(): Flow<Int>

    fun updatePreferredIntensity(intensity: Float): Boolean

    fun getPreferredIntensity(): Flow<Float>
}
