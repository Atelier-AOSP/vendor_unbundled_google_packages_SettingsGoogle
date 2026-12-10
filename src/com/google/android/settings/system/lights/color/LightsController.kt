/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.color

import android.content.Context
import android.graphics.Color
import android.hardware.lights.ColorSequence
import android.hardware.lights.Light
import android.hardware.lights.LightsManager
import android.hardware.lights.LightsRequest
import android.hardware.lights.MultiLightEffect
import android.util.Slog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Plays a pulsing preview of a color on the device's application lights. */
open class LightsController(context: Context) {

    private val lightsManager: LightsManager? = context.getSystemService(LightsManager::class.java)
    private val _isShowingLights = MutableStateFlow(false)
    open val isShowingLights: StateFlow<Boolean> = _isShowingLights.asStateFlow()
    private var lightsSession: LightsManager.LightsSession? = null
    private var stopJob: Job? = null

    private val allLights: List<Light> by lazy {
        lightsManager?.lights.orEmpty().filter { it.type == Light.LIGHT_TYPE_APPLICATION }
    }

    open fun start(color: Int, scope: CoroutineScope) {
        stop()
        if (lightsManager == null || allLights.isEmpty()) {
            Slog.w(TAG, "LightsManager not available or no lights found.")
            return
        }
        lightsSession = lightsManager.openSession()
        val dimmedColor =
            Color.argb(
                Color.alpha(color),
                (Color.red(color) * DIM_FACTOR).toInt(),
                (Color.green(color) * DIM_FACTOR).toInt(),
                (Color.blue(color) * DIM_FACTOR).toInt(),
            )
        val sequence =
            ColorSequence.Builder()
                .addControlPoint(BRIGHT_DELAY_MILLIS, color)
                .addControlPoint(DIM_DELAY_MILLIS, dimmedColor)
                .build()
        val effectBuilder = MultiLightEffect.Builder()
        for (light in allLights) {
            Slog.d(TAG, "Adding light sequence for light: ${light.name}")
            effectBuilder.addLightSequence(light, sequence)
        }
        effectBuilder.setIterations(ITERATIONS)
        val request = LightsRequest.Builder().setEffect(effectBuilder.build()).build()
        _isShowingLights.value = true
        stopJob = scope.launch {
            lightsSession?.requestLights(request)
            delay(PREVIEW_DURATION_MILLIS)
            _isShowingLights.value = false
        }
    }

    open fun stop() {
        stopJob?.cancel()
        stopJob = null
        _isShowingLights.value = false
        try {
            lightsSession?.close()
        } catch (e: Exception) {
            Slog.w(TAG, "Error stopping lights session.", e)
        } finally {
            lightsSession = null
        }
    }

    // ???: R8 inlined these constants; their names aren't recoverable.
    companion object {
        private const val TAG = "LightsController"
        private const val BRIGHT_DELAY_MILLIS = 750L
        private const val DIM_DELAY_MILLIS = 1750L
        private const val DIM_FACTOR = 0.3f
        private const val ITERATIONS = 3
        private const val PREVIEW_DURATION_MILLIS = 7500L
    }
}
