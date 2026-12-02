/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions

import com.android.settings.appfunctions.AbstractDeviceStateAppFunctionService
import com.android.settings.appfunctions.CatalystConfig
import com.android.settings.appfunctions.executors.AndroidApiStateMetadataProviderExecutor
import com.android.settings.appfunctions.executors.AndroidApiStateProviderExecutor
import com.android.settings.appfunctions.executors.CatalystStateMetadataProviderExecutor
import com.android.settings.appfunctions.executors.CatalystStateProviderExecutor
import com.android.settings.appfunctions.executors.DeviceStateExecutor
import com.android.settings.appfunctions.executors.StaticIntentProviderExecutor
import com.android.settings.appfunctions.getSettingsCatalystConfig
import com.google.android.settings.appfunctions.executors.GoogleStateProviderExecutor
import com.google.android.settings.appfunctions.executors.getSettingsGoogleCatalystConfig
import com.google.android.settings.appfunctions.intents.googleAccessibilityIntents
import com.google.android.settings.appfunctions.intents.googleAppsIntents
import com.google.android.settings.appfunctions.intents.googleBatteryIntents
import com.google.android.settings.appfunctions.intents.googleModesIntents
import com.google.android.settings.appfunctions.intents.googleNotificationsIntents
import com.google.android.settings.appfunctions.intents.googleOtherIntents
import com.google.android.settings.appfunctions.intents.googleSecurityIntents
import com.google.android.settings.appfunctions.intents.googleStorageIntents

/** Device state AppFunctions, extended with the SettingsGoogle screens, states and intents. */
class GoogleDeviceStateAppFunctionService : AbstractDeviceStateAppFunctionService() {

    override val deviceStateProviderExecutors: List<DeviceStateExecutor> by lazy {
        listOf(
            CatalystStateProviderExecutor(allCatalystConfig(), applicationContext, englishContext),
            AndroidApiStateProviderExecutor(applicationContext),
            GoogleStateProviderExecutor(applicationContext),
            StaticIntentProviderExecutor(
                listOf(
                    googleAppsIntents,
                    googleNotificationsIntents,
                    googleModesIntents,
                    googleStorageIntents,
                    googleAccessibilityIntents,
                    googleSecurityIntents,
                    googleBatteryIntents,
                    googleOtherIntents,
                )
            ),
        )
    }

    override val deviceStateMetadataProviderExecutors: List<DeviceStateExecutor> by lazy {
        listOf(
            CatalystStateMetadataProviderExecutor(
                allCatalystConfig(),
                applicationContext,
                englishContext,
            ),
            AndroidApiStateMetadataProviderExecutor(applicationContext),
        )
    }

    private fun allCatalystConfig() =
        CatalystConfig(
            getSettingsCatalystConfig().screenConfigs +
                getSettingsGoogleCatalystConfig().screenConfigs
        )
}
