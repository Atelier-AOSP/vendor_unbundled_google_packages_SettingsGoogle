/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions

import android.content.res.Resources
import android.util.Log
import com.android.settings.R
import com.android.settings.appfunctions.AbstractDeviceStateAppFunctionService
import com.android.settings.appfunctions.CatalystConfig
import com.android.settings.appfunctions.executors.AndroidApiStateMetadataProviderExecutor
import com.android.settings.appfunctions.executors.AndroidApiStateProviderExecutor
import com.android.settings.appfunctions.executors.CatalystStateMetadataV2ProviderExecutor
import com.android.settings.appfunctions.executors.CatalystV2StateProviderExecutor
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
import com.google.android.settings.experiments.PhenotypeProxy

/** Device state AppFunctions, extended with the SettingsGoogle screens, states and intents. */
class GoogleDeviceStateAppFunctionService : AbstractDeviceStateAppFunctionService() {

    override val deviceStateProviderExecutors: List<DeviceStateExecutor> by lazy {
        listOf(
            CatalystV2StateProviderExecutor(allCatalystConfig(), englishContext),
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
            CatalystStateMetadataV2ProviderExecutor(applicationContext),
            AndroidApiStateMetadataProviderExecutor(applicationContext),
        )
    }

    fun allCatalystConfig(): CatalystConfig {
        val screenConfigs =
            getSettingsCatalystConfig().screenConfigs +
                getSettingsGoogleCatalystConfig().screenConfigs
        val packageName =
            try {
                applicationContext.getString(R.string.config_settingsintelligence_package_name)
            } catch (e: Resources.NotFoundException) {
                SETTINGS_INTELLIGENCE_PACKAGE
            }
        val disallowedScreens =
            PhenotypeProxy.getStringListFlagByPackageAndKey(
                applicationContext,
                packageName.ifEmpty { SETTINGS_INTELLIGENCE_PACKAGE },
                FLAG_DISALLOWED_SCREENS,
                emptyList(),
            )
        if (disallowedScreens.isEmpty()) return CatalystConfig(screenConfigs)
        val disallowedScreenKeys = disallowedScreens.toSet()
        return CatalystConfig(
            screenConfigs.map {
                if (it.screenKey in disallowedScreenKeys) {
                    Log.w(
                        TAG,
                        "Disabling screenKey '${it.screenKey}' via Mendel dynamic disallow list.",
                    )
                    it.copy(enabled = false)
                } else {
                    it
                }
            }
        )
    }

    companion object {
        private const val TAG = "GoogleDeviceStateAppFunctionService"
        private const val SETTINGS_INTELLIGENCE_PACKAGE = "com.google.android.settings.intelligence"
        private const val FLAG_DISALLOWED_SCREENS =
            "CatalystDisallowListFeature__catalyst_disallowed_screens"
    }
}
