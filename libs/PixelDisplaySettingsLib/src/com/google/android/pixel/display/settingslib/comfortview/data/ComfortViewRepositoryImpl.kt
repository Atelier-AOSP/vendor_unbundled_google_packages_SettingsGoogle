/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.data

import kotlinx.coroutines.flow.Flow

class ComfortViewRepositoryImpl(
    private val comfortViewSettingsDataSource: ComfortViewSettingsDataSource
) : ComfortViewRepository {

    override fun getComfortViewEnabledSetting(): Flow<Int> =
        comfortViewSettingsDataSource.getComfortViewEnabledSettingFlow()

    override fun updateComfortViewEnabled(enabled: Int): Boolean =
        comfortViewSettingsDataSource.setComfortViewEnabledSetting(enabled)

    override fun updateAmbientAdaptation(enabled: Int): Boolean =
        comfortViewSettingsDataSource.setAmbientEnabledSetting(enabled)

    override fun isAmbientAdaptationEnabled(): Flow<Int> =
        comfortViewSettingsDataSource.getAmbientEnabledSettingFlow()

    override fun updatePreferredIntensity(intensity: Float): Boolean =
        comfortViewSettingsDataSource.setPreferredIntensitySetting(intensity)

    override fun getPreferredIntensity(): Flow<Float> =
        comfortViewSettingsDataSource.getPreferredIntensitySettingFlow()
}
