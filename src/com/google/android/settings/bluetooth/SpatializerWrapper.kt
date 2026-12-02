/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bluetooth

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioDeviceAttributes
import android.media.AudioManager
import android.media.Spatializer
import android.util.Log
import android.widget.Toast
import com.android.settings.bluetooth.Utils
import com.google.android.settings.R
import com.google.android.settingslib.dcservice.DcServiceClient
import java.util.concurrent.atomic.AtomicReference

/**
 * Reports head tracking only when the device service says the connected headset supports it. While
 * it doesn't, an enabled head tracker is turned off and turned back on once support returns.
 */
class SpatializerWrapper(
    private val mContext: Context,
    private val dcServiceClient: DcServiceClient,
    private val sp: Spatializer,
) : Spatializer(mContext.getSystemService(AudioManager::class.java)) {
    private val sharedPreferences: SharedPreferences =
        mContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val headTrackingShown = AtomicReference<Boolean>()

    override fun hasHeadTracker(device: AudioDeviceAttributes): Boolean {
        val hasHeadTracker = sp.hasHeadTracker(device)
        Log.i(TAG, "hasHeadTracker: Spatializer return $hasHeadTracker")
        if (!hasHeadTracker) return false

        val remoteDevice =
            Utils.getLocalBluetoothManager(mContext)
                .bluetoothAdapter
                .getRemoteDevice(device.address)
        val available = dcServiceClient.isHeadTrackingAvailable(remoteDevice)
        Log.i(TAG, "hasHeadTracker: DcService response: $available")
        if (available) {
            restoreSavedHeadTrackingState(remoteDevice.address, device)
        } else {
            saveHeadTrackingState(remoteDevice.address, device)
        }
        // Toast only when availability changes after the first check.
        if (
            !headTrackingShown.compareAndSet(null, available) &&
                headTrackingShown.compareAndSet(!available, available)
        ) {
            mContext.mainExecutor.execute {
                Toast.makeText(
                        mContext,
                        if (available) R.string.spatial_audio_head_tracking_available
                        else R.string.spatial_audio_head_tracking_unavailable,
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            }
        }
        return available
    }

    private fun saveHeadTrackingState(address: String, device: AudioDeviceAttributes) {
        if (!sp.isHeadTrackerEnabled(device) || sharedPreferences.contains(address)) return
        Log.i(TAG, "Save head tracking enable state for device: $address")
        sharedPreferences.edit().putBoolean(address, true).apply()
        sp.setHeadTrackerEnabled(false, device)
    }

    private fun restoreSavedHeadTrackingState(address: String, device: AudioDeviceAttributes) {
        if (sharedPreferences.getBoolean(address, false)) {
            sharedPreferences.edit().remove(address).apply()
            Log.i(TAG, "Restore head tracking enabled state for device: $address")
            sp.setHeadTrackerEnabled(true, device)
        }
    }

    companion object {
        private const val TAG = "SpatializerWrapper"
        private const val PREF_NAME = "HEAD_TRACKING_ENABLED_SET_PREF"
    }
}
