/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.data

import kotlinx.coroutines.flow.Flow

interface ComfortViewSettingsDataSource {
    fun setComfortViewEnabledSetting(enabled: Int): Boolean

    fun getComfortViewEnabledSettingFlow(): Flow<Int>

    fun setAmbientEnabledSetting(enabled: Int): Boolean

    fun getAmbientEnabledSettingFlow(): Flow<Int>

    fun setPreferredIntensitySetting(intensity: Float): Boolean

    fun getPreferredIntensitySettingFlow(): Flow<Float>
}
