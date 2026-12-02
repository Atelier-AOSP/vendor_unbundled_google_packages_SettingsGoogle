/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bluetooth

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.android.settings.bluetooth.Utils

/** Turns LE Audio on or off for a device on request of a privileged Bluetooth app. */
class LeAudioProfileEnablementRequestReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_UPDATE_LE_AUDIO_PROFILE) return
        val device =
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                ?: return
        val enabled = intent.getBooleanExtra(EXTRA_NEW_STATE, false)
        Log.d(TAG, "Set ${device.anonymizedAddress} LeAudio enabled to $enabled")
        val localBtManager = Utils.getLocalBtManager(context)
        val cachedDevice = localBtManager.cachedDeviceManager.findDevice(device) ?: return
        Utils.setLeAudioEnabled(localBtManager, cachedDevice, enabled)
    }

    companion object {
        private const val TAG = "LeAudioEnableReceiver"
        private const val ACTION_UPDATE_LE_AUDIO_PROFILE =
            "com.google.android.settings.bluetooth.UPDATE_LE_AUDIO_PROFILE"
        private const val EXTRA_NEW_STATE = "NEW_STATE"
    }
}
