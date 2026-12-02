/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.text.TextUtils
import android.util.Log
import com.android.settingslib.spaprivileged.database.contentChangeFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Repository reading and updating Connectivity Helper settings via ConnectivityMonitor. */
class ConnectivityHelperRepository(
    private val context: Context,
    private val callQualityDefaultValue: Boolean,
    private val deviceToDeviceDefaultValue: Boolean,
) {
    data class ConnectivityHelperResult(
        val isFeatureEnabled: Boolean,
        val callQualityFeatureState: Boolean,
        val deviceToDeviceFeatureState: Boolean,
    )

    suspend fun setCallQualitySettingsValue(isChecked: Boolean): Boolean =
        setSettingsValue(isChecked, KEY_ON_DEVICE_NOTIFICATIONS)

    suspend fun setDeviceToDeviceSettingsValue(isChecked: Boolean): Boolean =
        setSettingsValue(isChecked, KEY_D2D_NOTIFICATIONS)

    private suspend fun setSettingsValue(isChecked: Boolean, uiKey: String): Boolean =
        withContext(Dispatchers.Default) {
            val values =
                ContentValues().apply { put(uiKey, if (isChecked) VALUE_ON else VALUE_OFF) }
            try {
                Log.d(TAG, "set $uiKey as $isChecked")
                context.contentResolver.update(SETTINGS_URI, values, null, null) > 0
            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "setSettingsValue get exception: $e")
                false
            }
        }

    fun connectivityHelperFlow(): Flow<ConnectivityHelperResult> =
        context
            .contentChangeFlow(SETTINGS_URI)
            .map { queryStateFromContentProvider() }
            .catch { e -> Log.e(TAG, "ContentProvider is not available, Error: $e") }
            .conflate()
            .flowOn(Dispatchers.Default)

    private fun queryStateFromContentProvider(): ConnectivityHelperResult {
        Log.d(TAG, "query the state from ContentProvider")
        var isFeatureEnabled = false
        var callQualityFeatureState = callQualityDefaultValue
        var deviceToDeviceFeatureState = deviceToDeviceDefaultValue

        context.contentResolver.query(SETTINGS_URI, null, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val key = cursor.getString(cursor.getColumnIndex(COLUMN_KEY))
                val value = cursor.getString(cursor.getColumnIndex(COLUMN_VALUE))
                if (TextUtils.isEmpty(key) || TextUtils.isEmpty(value)) {
                    continue
                }
                when (key) {
                    KEY_FEATURE_CONTROL -> isFeatureEnabled = value == VALUE_ON
                    KEY_ON_DEVICE_NOTIFICATIONS -> callQualityFeatureState = value == VALUE_ON
                    KEY_D2D_NOTIFICATIONS -> deviceToDeviceFeatureState = value == VALUE_ON
                }
                Log.d(TAG, "get $key , Value: $value")
            }
        }
        val result =
            ConnectivityHelperResult(
                isFeatureEnabled = isFeatureEnabled,
                callQualityFeatureState = callQualityFeatureState,
                deviceToDeviceFeatureState = deviceToDeviceFeatureState,
            )
        Log.d(TAG, "Result: $result")
        return result
    }

    companion object {
        private const val TAG = "ConnectivityHelperRepository"
        private const val COLUMN_KEY = "KEY"
        private const val COLUMN_VALUE = "VALUE"
        private const val KEY_FEATURE_CONTROL = "feature_control"
        private const val KEY_ON_DEVICE_NOTIFICATIONS = "on_device_notifications"
        private const val KEY_D2D_NOTIFICATIONS = "d2d_notifications"
        private const val VALUE_ON = "on"
        private const val VALUE_OFF = "off"

        val SETTINGS_URI: Uri =
            Uri.parse(
                "content://com.google.android.connectivitymonitor.connectivityhelperprovider/settings"
            )
    }
}
