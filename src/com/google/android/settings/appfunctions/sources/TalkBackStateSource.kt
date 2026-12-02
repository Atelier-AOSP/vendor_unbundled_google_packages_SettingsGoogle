/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.sources

import android.content.ComponentName
import android.content.Context
import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.stateprovidersources.DeviceStateSource
import com.android.settings.appfunctions.stateprovidersources.SharedDeviceStateData
import com.android.settingslib.accessibility.AccessibilityUtils
import com.google.android.appfunctions.schema.common.v1.devicestate.DeviceStateItem
import com.google.android.appfunctions.schema.common.v1.devicestate.PerScreenDeviceStates

class TalkBackStateSource : DeviceStateSource {
    override val appFunctionType: DeviceStateAppFunctionType =
        DeviceStateAppFunctionType.GET_UNCATEGORIZED

    override suspend fun get(
        context: Context,
        sharedDeviceStateData: SharedDeviceStateData,
    ): List<PerScreenDeviceStates> {
        val isEnabled =
            AccessibilityUtils.getEnabledServicesFromSettings(context)
                .contains(TALKBACK_SERVICE_NAME)
        val item =
            DeviceStateItem(
                key = "talkback_enabled",
                purpose = "talkback_enabled",
                jsonValue = isEnabled.toString(),
            )
        return listOf(
            PerScreenDeviceStates(description = "TalkBack", deviceStateItems = listOf(item))
        )
    }

    companion object {
        private val TALKBACK_SERVICE_NAME =
            ComponentName(
                "com.google.android.marvin.talkback",
                "com.google.android.marvin.talkback.TalkBackService",
            )
    }
}
