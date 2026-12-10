/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn.receiver

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.google.android.settings.dawn.JobSchedulerHelper
import com.google.android.settings.dawn.OnboardingStateManager
import com.google.android.settings.dawn.OnboardingStateRepository
import com.google.android.settings.dawn.OnboardingUtils
import com.google.android.settings.intelligence.modules.transit.service.IDataAccessCallback
import com.google.android.settings.intelligence.modules.transit.service.IDataAccessService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

class BootAndPackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Log.d(TAG, "Received action: ${intent.action}. Scheduling cleanup job.")
                JobSchedulerHelper.scheduleCleanupJob(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        val state = OnboardingStateRepository(context).loadOnboardingState()
                        val stateManager = OnboardingStateManager()
                        val completedInV1 =
                            OnboardingUtils.getAccounts(context).any {
                                stateManager.hasCompletedOnboarding(it.name, state)
                            }
                        if (completedInV1) {
                            Log.d(TAG, "Detected onboarding completed in V1. Syncing state...")
                            val success =
                                withTimeoutOrNull(SYNC_TIMEOUT_MILLIS) {
                                    bindAndSyncToService(context)
                                }
                            Log.d(TAG, "Sync completed. Success = ${success ?: false}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error syncing onboarding state", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            else -> Log.w(TAG, "Received an unexpected action: ${intent.action}")
        }
    }

    /** Marks onboarding completed in the SettingsIntelligence transit data store. */
    private suspend fun bindAndSyncToService(context: Context): Boolean =
        suspendCancellableCoroutine { continuation ->
            val appContext = context.applicationContext
            val intent =
                Intent().apply {
                    component = ComponentName(SETTINGS_INTELLIGENCE_PACKAGE, DATA_ACCESS_SERVICE)
                }
            val connection =
                object : ServiceConnection {
                    private var isUnbound = false

                    private fun safeUnbind() {
                        if (isUnbound) {
                            return
                        }
                        try {
                            appContext.unbindService(this)
                            isUnbound = true
                        } catch (e: Exception) {
                            Log.e(TAG, "Error during unbindService", e)
                        }
                    }

                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        try {
                            val dataAccessService = IDataAccessService.Stub.asInterface(service)
                            val request =
                                JSONObject()
                                    .apply {
                                        put(KEY_ACTION, ACTION_SET_DATASTORE)
                                        put(KEY_DATASTORE_KEY, KEY_ONBOARDING_COMPLETED)
                                        put(KEY_DATASTORE_VALUE, "true")
                                    }
                                    .toString()
                            val callback =
                                object : IDataAccessCallback.Stub() {
                                    override fun onDataReceived(dataJson: String?) {
                                        Log.d(TAG, "onDataReceived: $dataJson")
                                        if (continuation.isActive) {
                                            continuation.resume(true)
                                        }
                                        safeUnbind()
                                    }

                                    override fun onError(
                                        action: String?,
                                        errorCode: String?,
                                        errorMessage: String?,
                                    ) {
                                        Log.e(
                                            TAG,
                                            "onError: action=$action, code=$errorCode," +
                                                " msg=$errorMessage",
                                        )
                                        if (continuation.isActive) {
                                            continuation.resume(false)
                                        }
                                        safeUnbind()
                                    }
                                }
                            dataAccessService.requestBackendData(request, callback)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error during AIDL call", e)
                            if (continuation.isActive) {
                                continuation.resumeWithException(e)
                            }
                            safeUnbind()
                        }
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        Log.w(TAG, "Service disconnected prematurely")
                        if (continuation.isActive) {
                            continuation.resume(false)
                        }
                        safeUnbind()
                    }

                    override fun onNullBinding(name: ComponentName?) {
                        Log.e(TAG, "Null binding received")
                        if (continuation.isActive) {
                            continuation.resume(false)
                        }
                        safeUnbind()
                    }
                }
            if (!appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)) {
                Log.e(TAG, "Failed to bind to sync service")
                if (continuation.isActive) {
                    continuation.resume(false)
                }
            }
            continuation.invokeOnCancellation {
                Log.w(TAG, "Sync coroutine cancelled, forcing unbind")
                try {
                    appContext.unbindService(connection)
                } catch (e: Exception) {}
            }
        }

    companion object {
        private const val TAG = "BootAndPackageReplacedReceiver"
        private const val SETTINGS_INTELLIGENCE_PACKAGE = "com.google.android.settings.intelligence"
        private const val DATA_ACCESS_SERVICE =
            "com.google.android.settings.intelligence.modules.transit.service.DataAccessService"
        private const val KEY_ACTION = "ACTION"
        private const val ACTION_SET_DATASTORE = "setDatastore"
        private const val KEY_DATASTORE_KEY = "dataStoreKey"
        private const val KEY_DATASTORE_VALUE = "dataStoreValue"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val SYNC_TIMEOUT_MILLIS = 10_000L
    }
}
