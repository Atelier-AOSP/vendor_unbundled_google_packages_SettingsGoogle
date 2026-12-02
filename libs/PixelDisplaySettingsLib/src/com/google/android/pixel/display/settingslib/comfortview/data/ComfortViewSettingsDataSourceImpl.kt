/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview.data

import android.content.Context
import android.net.Uri
import android.provider.Settings
import com.google.android.pixel.display.settingslib.comfortview.contentUriChangesFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ComfortViewSettingsDataSourceImpl(
    private val context: Context,
    private val userId: Int = context.userId,
) : ComfortViewSettingsDataSource {

    override fun setComfortViewEnabledSetting(enabled: Int): Boolean =
        setSystemSettingValue(Settings.System.CV_ENABLED, enabled)

    override fun getComfortViewEnabledSettingFlow(): Flow<Int> =
        getSystemSettingIntFlow(Settings.System.CV_ENABLED, 0)

    override fun setAmbientEnabledSetting(enabled: Int): Boolean =
        setSystemSettingValue(Settings.System.CV_DYNAMIC_ENABLED, enabled)

    override fun getAmbientEnabledSettingFlow(): Flow<Int> =
        getSystemSettingIntFlow(Settings.System.CV_DYNAMIC_ENABLED, 1)

    override fun setPreferredIntensitySetting(intensity: Float): Boolean =
        setSystemSettingValue(Settings.System.CV_PREFERRED_INTENSITY, intensity)

    override fun getPreferredIntensitySettingFlow(): Flow<Float> =
        getSystemSettingFloatFlow(Settings.System.CV_PREFERRED_INTENSITY, 0.5f)

    private fun getSystemSettingIntFlow(settingName: String, default: Int): Flow<Int> =
        context
            .contentUriChangesFlow(getSystemSettingUri(settingName), userId)
            .map {
                Settings.System.getStringForUser(context.contentResolver, settingName, userId)
                    ?.toIntOrNull() ?: default
            }
            .distinctUntilChanged()
            .conflate()

    private fun setSystemSettingValue(settingName: String, value: Int): Boolean =
        Settings.System.putStringForUser(
            context.contentResolver,
            settingName,
            value.toString(),
            userId,
        )

    private fun getSystemSettingFloatFlow(settingName: String, default: Float): Flow<Float> =
        context
            .contentUriChangesFlow(getSystemSettingUri(settingName), userId)
            .map {
                Settings.System.getStringForUser(context.contentResolver, settingName, userId)
                    ?.toFloatOrNull() ?: default
            }
            .distinctUntilChanged()
            .conflate()

    private fun setSystemSettingValue(settingName: String, value: Float): Boolean =
        Settings.System.putStringForUser(
            context.contentResolver,
            settingName,
            value.toString(),
            userId,
        )

    private fun getSystemSettingUri(settingName: String): Uri =
        Settings.System.getUriFor(settingName)
}
