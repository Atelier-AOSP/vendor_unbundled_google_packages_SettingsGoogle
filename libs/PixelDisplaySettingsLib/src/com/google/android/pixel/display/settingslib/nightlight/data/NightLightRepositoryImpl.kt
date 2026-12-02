/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.nightlight.data

import android.content.Context
import android.hardware.display.ColorDisplayManager
import android.hardware.display.NightDisplayListener
import android.os.Handler
import java.time.LocalTime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class NightLightRepositoryImpl(
    private val colorDisplayManager: ColorDisplayManager,
    private val context: Context,
    private val nightDisplayListenerProvider: NightDisplayListenerProvider,
) : NightLightRepository {

    override val nightLightSettingsChanges: Flow<NightLightSettingChange> = callbackFlow {
        val listener = nightDisplayListenerProvider.createListener()
        val callback =
            object : NightDisplayListener.Callback {
                override fun onActivated(activated: Boolean) {
                    trySend(NightLightSettingChange.Activated(activated))
                }

                override fun onAutoModeChanged(autoMode: Int) {
                    trySend(NightLightSettingChange.AutoModeChanged(autoMode))
                }

                override fun onCustomStartTimeChanged(startTime: LocalTime) {
                    trySend(NightLightSettingChange.CustomStartTimeChanged(startTime))
                }

                override fun onCustomEndTimeChanged(endTime: LocalTime) {
                    trySend(NightLightSettingChange.CustomEndTimeChanged(endTime))
                }

                override fun onColorTemperatureChanged(colorTemperature: Int) {
                    trySend(NightLightSettingChange.ColorTemperatureChanged(colorTemperature))
                }
            }
        listener.setCallback(callback)
        awaitClose { listener.setCallback(null) }
    }

    override fun isNightLightActivated(): Boolean = colorDisplayManager.isNightDisplayActivated

    override fun setNightLightActivated(activated: Boolean) {
        colorDisplayManager.setNightDisplayActivated(activated)
    }

    override fun getNightLightAutoMode(): Int = colorDisplayManager.nightDisplayAutoMode

    override fun setNightLightAutoMode(autoMode: Int) {
        colorDisplayManager.setNightDisplayAutoMode(autoMode)
    }

    override fun getNightLightCustomStartTime(): LocalTime =
        colorDisplayManager.nightDisplayCustomStartTime

    override fun setNightLightCustomStartTime(startTime: LocalTime) {
        colorDisplayManager.setNightDisplayCustomStartTime(startTime)
    }

    override fun getNightLightCustomEndTime(): LocalTime =
        colorDisplayManager.nightDisplayCustomEndTime

    override fun setNightLightCustomEndTime(endTime: LocalTime) {
        colorDisplayManager.setNightDisplayCustomEndTime(endTime)
    }

    override fun getNightLightColorTemperature(): Int =
        colorDisplayManager.nightDisplayColorTemperature

    override fun setNightLightColorTemperature(colorTemperature: Int) {
        colorDisplayManager.setNightDisplayColorTemperature(colorTemperature)
    }

    override fun getNightLightMaxColorTemperature(): Int =
        ColorDisplayManager.getMaximumColorTemperature(context)

    override fun getNightLightMinColorTemperature(): Int =
        ColorDisplayManager.getMinimumColorTemperature(context)
}

open class NightDisplayListenerProvider(
    private val context: Context,
    private val handler: Handler,
) {
    open fun createListener(): NightDisplayListener = NightDisplayListener(context, handler)
}
