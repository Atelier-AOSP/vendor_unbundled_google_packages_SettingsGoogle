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

    fun deviceHasLights(): Boolean =
        hasLightAnimationFeedbackLights() || hasFavoriteCallsLights() || hasFavoriteMessageLights()

    fun hasLightAnimationFeedbackLights(): Boolean =
        isLightAnimationsEnabled() &&
            lightsManager?.lights?.any { it.type == Light.LIGHT_TYPE_APPLICATION } ?: false

    fun hasFavoriteCallsLights(): Boolean =
        !DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context) &&
            isFavoritesIncomingCallLightsEnabled() &&
            hasLightAnimationFeedbackLights()

    fun hasFavoriteMessageLights(): Boolean =
        !DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context) &&
            isFavoritesMessageLightsEnabled() &&
            hasLightAnimationFeedbackLights()

    companion object {
        // ???: stock returns constants from these three; the flags R8 folded them from are
        // unknown.
        private fun isLightAnimationsEnabled() = true

        private fun isFavoritesIncomingCallLightsEnabled() = true

        fun isFavoritesMessageLightsEnabled() = true

        fun isFeatureEnabled(): Boolean =
            isLightAnimationsEnabled() &&
                (isFavoritesIncomingCallLightsEnabled() || isFavoritesMessageLightsEnabled())
    }
}
