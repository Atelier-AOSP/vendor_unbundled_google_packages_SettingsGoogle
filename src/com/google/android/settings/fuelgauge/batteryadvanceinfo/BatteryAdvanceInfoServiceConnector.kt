/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batteryadvanceinfo

import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.android.settings.fuelgauge.batteryusage.BatteryDiffData
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory

/** Binds to the Turbo GenAI service and sends it battery usage summary requests. */
class BatteryAdvanceInfoServiceConnector(
    private val context: Context,
    private val listener: BatteryAdvanceInfoServiceListener,
) {
    private val metricsFeatureProvider = featureFactory.metricsFeatureProvider

    @VisibleForTesting var serviceMessenger: Messenger? = null

    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                Log.d(TAG, "onServiceConnected: $service")
                if (serviceMessenger != null) {
                    Log.w(TAG, "Service already connected, messenger: ${serviceMessenger?.binder}")
                    disconnectService()
                }
                val messenger = Messenger(service)
                serviceMessenger = messenger
                listener.onServiceConnected(messenger)
            }

            override fun onServiceDisconnected(name: ComponentName) {
                Log.d(TAG, "onServiceDisconnected")
                disconnectService()
            }

            override fun onBindingDied(name: ComponentName?) {
                Log.d(TAG, "onBindingDied")
                disconnectService()
            }

            override fun onNullBinding(name: ComponentName?) {
                Log.d(TAG, "onNullBinding")
                disconnectService()
            }
        }

    fun bindToService(): Boolean {
        if (serviceMessenger != null) {
            Log.d(TAG, "Service already bound.")
            serviceMessenger?.let { listener.onServiceConnected(it) }
            return true
        }
        metricsFeatureProvider.action(
            context,
            SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_START_CONNECTION,
        )
        return runCatching {
                context
                    .bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
                    .also {
                        if (!it) {
                            metricsFeatureProvider.action(
                                context,
                                SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_CONNECTION_FAILED,
                            )
                            Log.e(TAG, "bindService returned false")
                        }
                    }
            }
            .onFailure {
                Log.e(TAG, "bindService failed", it)
                metricsFeatureProvider.action(
                    context,
                    SettingsEnums.ACTION_BATTERY_ADVANCED_INFO_CONNECTION_FAILED,
                )
            }
            .getOrDefault(false)
    }

    fun unbindFromService() {
        if (serviceMessenger == null) {
            return
        }
        Log.d(TAG, "unbindFromService")
        try {
            context.unbindService(serviceConnection)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "IllegalArgumentException", e)
        }
        serviceMessenger = null
    }

    fun sendModelCheckReadiness(replyTo: Messenger) {
        sendRequest(readinessCheckInput, replyTo)
    }

    fun sendBatteryAdvanceInfoRequest(
        resultTypes: Array<ResultType>,
        replyTo: Messenger,
        targetIndex: Int,
        batteryDiffDataMap: Map<Int?, Map<Int?, BatteryDiffData?>?>?,
    ) {
        val usageData = BatteryUsageDataConverter.convertToProtoMap(batteryDiffDataMap)
        for (resultType in resultTypes) {
            val request =
                RequestClientInput.newBuilder()
                    .setResultType(resultType)
                    .setTargetIndex(targetIndex)
                    .setForce(false)
                    .setRequestedCode(context.resources.configuration.locales[0].language)
            if (usageData.isNotEmpty()) {
                request.putAllUsageData(usageData)
            }
            sendRequest(ClientInput.newBuilder().setRequestClientResult(request).build(), replyTo)
        }
    }

    fun sendBatteryAdvanceInfoResponse(response: SubmitResponseInput, replyTo: Messenger) {
        sendRequest(ClientInput.newBuilder().setSubmitResponse(response).build(), replyTo)
    }

    private fun sendRequest(clientInput: ClientInput, replyTo: Messenger) {
        if (serviceMessenger == null) {
            Log.w(TAG, "service not connected")
            return
        }
        try {
            val input = clientInput.toByteArray()
            val message = Message.obtain(null as Handler?, MSG_GEN_AI_REQUEST)
            message.replyTo = replyTo
            message.data = Bundle().apply { putByteArray(KEY_GEN_AI_INPUT_PROTO, input) }
            serviceMessenger?.send(message)
        } catch (e: Exception) {
            Log.e(TAG, "Exception sending ClientInput", e)
        }
    }

    private fun disconnectService() {
        val messenger = serviceMessenger ?: return
        Log.d(TAG, "disconnectService: ${messenger.binder}")
        serviceMessenger = null
        listener.onServiceDisconnected()
    }

    private companion object {
        const val TAG = "BatteryAdvanceInfoServiceConnector"
        const val TURBO_PACKAGE_NAME = "com.google.android.apps.turbo"
        const val GEN_AI_SERVICE_CLASS_NAME =
            "com.google.android.apps.turbo.genaiservice.service.GenAiService"
        const val KEY_GEN_AI_INPUT_PROTO =
            "com.google.android.apps.turbo.genaiservice.KEY_GEN_AI_INPUT_PROTO"
        const val MSG_GEN_AI_REQUEST = 1

        val serviceIntent =
            Intent().apply {
                component = ComponentName(TURBO_PACKAGE_NAME, GEN_AI_SERVICE_CLASS_NAME)
            }

        val readinessCheckInput: ClientInput =
            ClientInput.newBuilder()
                .setCheckReadinessInput(CheckReadinessInput.getDefaultInstance())
                .build()
    }
}
