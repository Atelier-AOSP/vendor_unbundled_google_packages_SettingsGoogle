/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.domain

import android.content.Context
import android.hardware.lights.Light
import android.hardware.lights.LightsManager
import com.android.settings.utils.DesktopSettingsUtils

/** Checks which light animations the device's hardware lights support. */
class LightAvailabilityChecker(private val context: Context) {

    private val lightsManager by lazy {
        context.getSystemService(Context.LIGHTS_SERVICE) as? LightsManager
    }

    fun deviceHasLights(): Boolean = hasLightAnimationFeedbackLights() || hasFavoriteCallsLights()

    fun hasLightAnimationFeedbackLights(): Boolean =
        lightsManager?.lights?.any { it.type == Light.LIGHT_TYPE_APPLICATION } ?: false

    fun hasFavoriteCallsLights(): Boolean {
        // ???: stock evaluates this and then always returns false; the condition R8 folded away
        // is unknown.
        DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context)
        return false
    }
}
