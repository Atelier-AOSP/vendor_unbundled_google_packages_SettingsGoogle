/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.executors

import android.app.appsearch.GenericDocument
import android.content.Context
import android.util.Log
import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.DeviceStateProviderExecutorResult
import com.android.settings.appfunctions.executors.DeviceStateExecutor
import com.android.settings.appfunctions.stateprovidersources.DeviceStateSource
import com.android.settings.appfunctions.stateprovidersources.SharedDeviceStateData
import com.google.android.settings.appfunctions.sources.TalkBackStateSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Gathers the device states only SettingsGoogle knows about. */
class GoogleStateProviderExecutor(private val context: Context) : DeviceStateExecutor {
    private val settingStates: List<DeviceStateSource> = listOf(TalkBackStateSource())

    override suspend fun execute(
        appFunctionType: DeviceStateAppFunctionType,
        params: GenericDocument?,
    ): DeviceStateProviderExecutorResult {
        val sharedDeviceStateData = SharedDeviceStateData(context)
        val states = coroutineScope {
            settingStates
                .filter { it.appFunctionType == appFunctionType }
                .map { provider ->
                    async {
                        val providerName = provider::class.simpleName
                        try {
                            provider.get(context, sharedDeviceStateData)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error getting device state from $providerName", e)
                            null
                        }
                    }
                }
                .mapNotNull { it.await() }
        }
        return DeviceStateProviderExecutorResult(states.flatten())
    }

    companion object {
        private const val TAG = "GoogleStateProviderExecutor"
    }
}
