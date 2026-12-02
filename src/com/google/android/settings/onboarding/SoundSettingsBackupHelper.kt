/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.onboarding

import android.app.ActivityThread
import android.app.backup.BackupAgent
import android.app.backup.BackupDataInputStream
import android.app.backup.BackupDataOutput
import android.app.backup.BackupHelper
import android.app.backup.BackupRestoreEventLogger
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.util.Log
import com.android.settings.core.TogglePreferenceController
import com.android.settings.notification.SpatialAudioPreferenceController
import com.android.settings.notification.SpatialAudioWiredHeadphonesController
import com.google.android.settings.R
import com.google.android.settings.accessibility.AdaptiveHapticsTogglePreferenceController
import com.google.android.settings.accessibility.AdaptiveVibrationTogglePreferenceController
import java.io.IOException

/**
 * Backs up the speaker volumes, ringer mode, spatial audio and adaptive vibration settings for
 * device-to-device transfers, and restores those the user hasn't changed yet.
 */
class SoundSettingsBackupHelper(
    private val context: Context,
    logger: BackupRestoreEventLogger,
    private val prefName: String,
) : BackupHelper {

    private val audioManager = context.getSystemService(AudioManager::class.java)!!
    private val spatialAudioWiredHeadphonesController =
        SpatialAudioWiredHeadphonesController(context, UNUSED_KEY)
    private val spatialAudioPreferenceController =
        SpatialAudioPreferenceController(context, UNUSED_KEY)
    private val adaptiveAlertController =
        AdaptiveHapticsTogglePreferenceController(context, UNUSED_KEY)
    private val adaptiveVibrationController =
        AdaptiveVibrationTogglePreferenceController(context, UNUSED_KEY)
    private val soundBackupLogger = SoundSettingEventLogger(logger)

    /** Backup key to the Settings.System volume key and stream type. */
    private val volumeMap =
        mapOf(
            KEY_VOLUME_ALARM_RATIO to ("volume_alarm_speaker" to AudioManager.STREAM_ALARM),
            KEY_VOLUME_MEDIA_RATIO to ("volume_music_speaker" to AudioManager.STREAM_MUSIC),
            KEY_VOLUME_CALL_RATIO to ("volume_voice_earpiece" to AudioManager.STREAM_VOICE_CALL),
            KEY_VOLUME_RING_RATIO to ("volume_ring_speaker" to AudioManager.STREAM_RING),
            KEY_VOLUME_NOTIFICATION_RATIO to
                ("volume_notification_speaker" to AudioManager.STREAM_NOTIFICATION),
        )

    /** Backup key to the preference key and its controller. */
    private val prefControllerMap: Map<String, Pair<String, TogglePreferenceController>> =
        mapOf(
            KEY_WIRED_HEADPHONES to
                (KEY_SPATIAL_AUDIO_WIRED_HEADPHONES to spatialAudioWiredHeadphonesController),
            KEY_SPEAKER_ON to (KEY_SPATIAL_AUDIO to spatialAudioPreferenceController),
            KEY_ADAPTIVE_ALERT to (KEY_ADAPTIVE_ALERT_VIBRATION to adaptiveAlertController),
            KEY_ADAPTIVE_HAPTICS_V2 to (KEY_ADAPTIVE_VIBRATION to adaptiveVibrationController),
        )

    /** Backup key to the logged data type. */
    private val backupKeyMap =
        mapOf(
            KEY_VOLUME_ALARM_RATIO to SoundSettingEventLogger.VOLUME_STREAM_TYPE_ALARM,
            KEY_VOLUME_MEDIA_RATIO to SoundSettingEventLogger.VOLUME_STREAM_TYPE_MEDIA,
            KEY_VOLUME_CALL_RATIO to SoundSettingEventLogger.VOLUME_STREAM_TYPE_CALL,
            KEY_VOLUME_RING_RATIO to SoundSettingEventLogger.VOLUME_STREAM_TYPE_RING,
            KEY_VOLUME_NOTIFICATION_RATIO to
                SoundSettingEventLogger.VOLUME_STREAM_TYPE_NOTIFICATION,
            KEY_WIRED_HEADPHONES to SoundSettingEventLogger.TYPE_SPATIAL_AUDIO_WIRED_HEADPHONES,
            KEY_SPEAKER_ON to SoundSettingEventLogger.TYPE_SPATIAL_AUDIO_SPEAKER_ON,
            KEY_ADAPTIVE_ALERT to SoundSettingEventLogger.TYPE_ADAPTIVE_ALERT_VIBRATION,
            KEY_ADAPTIVE_HAPTICS_V2 to SoundSettingEventLogger.TYPE_ADAPTIVE_HAPTICS_V2,
        )

    /** Stream type to the volume to restore and its logged data type. */
    private val volumeDataMap = HashMap<Int, Pair<Int, String>>()
    private var hasRestoreVolume = false
    private var restoredRingerMode = NOT_RESTORED

    override fun performBackup(
        oldState: ParcelFileDescriptor,
        data: BackupDataOutput,
        newState: ParcelFileDescriptor,
    ) {
        if (data.transportFlags and BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER == 0) return
        try {
            if (isSpeakerMode()) {
                backupVolumeRatio(data, AudioManager.STREAM_ALARM, KEY_VOLUME_ALARM_RATIO)
                backupVolumeRatio(data, AudioManager.STREAM_MUSIC, KEY_VOLUME_MEDIA_RATIO)
                backupVolumeRatio(data, AudioManager.STREAM_VOICE_CALL, KEY_VOLUME_CALL_RATIO)
                backupVolumeRatio(data, AudioManager.STREAM_RING, KEY_VOLUME_RING_RATIO)
                backupVolumeRatio(
                    data,
                    AudioManager.STREAM_NOTIFICATION,
                    KEY_VOLUME_NOTIFICATION_RATIO,
                )
                writeBackupData(data, KEY_RINGER_MODE, audioManager.ringerModeInternal.toString())
                soundBackupLogger.onDataBackup(SoundSettingEventLogger.TYPE_RINGER_MODE)
                Log.i(TAG, "Backup ringer mode = ${audioManager.ringerModeInternal}")
            }
            backupSwitchSetting(
                data,
                KEY_WIRED_HEADPHONES,
                SoundSettingEventLogger.TYPE_SPATIAL_AUDIO_WIRED_HEADPHONES,
            )
            backupSwitchSetting(
                data,
                KEY_SPEAKER_ON,
                SoundSettingEventLogger.TYPE_SPATIAL_AUDIO_SPEAKER_ON,
            )
            if (isAdaptiveVibrationSupportVendorControl()) {
                backupSwitchSetting(
                    data,
                    KEY_ADAPTIVE_HAPTICS_V2,
                    SoundSettingEventLogger.TYPE_ADAPTIVE_HAPTICS_V2,
                )
            } else {
                backupSwitchSetting(
                    data,
                    KEY_ADAPTIVE_ALERT,
                    SoundSettingEventLogger.TYPE_ADAPTIVE_ALERT_VIBRATION,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to backup.", e)
        }
    }

    override fun restoreEntity(data: BackupDataInputStream) {
        val size = data.size()
        val bytes = ByteArray(size)
        try {
            data.read(bytes, 0, size)
            if (size == 0) return
            val key = data.key
            val value = String(bytes, Charsets.UTF_8)
            when (key) {
                KEY_VOLUME_ALARM_RATIO,
                KEY_VOLUME_MEDIA_RATIO,
                KEY_VOLUME_CALL_RATIO,
                KEY_VOLUME_RING_RATIO,
                KEY_VOLUME_NOTIFICATION_RATIO -> restoreVolumeRatio(key, value)
                KEY_RINGER_MODE -> restoreRingerMode(value)
                KEY_WIRED_HEADPHONES,
                KEY_SPEAKER_ON -> restoreSwitchSetting(key, value)
                KEY_ADAPTIVE_ALERT,
                KEY_ADAPTIVE_HAPTICS_V2 -> restoreAdaptiveHapticsSettings(key, value)
            }
            performRestoreVolumeAndRingerModeIfNeeded()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load BackupDataInputStream.", e)
        }
    }

    override fun writeNewStateDescription(newState: ParcelFileDescriptor) {}

    private fun backupVolumeRatio(data: BackupDataOutput, streamType: Int, key: String) {
        val dataType = backupKeyMap[key]
        val ratio =
            audioManager.getStreamVolume(streamType) * 1.0f /
                audioManager.getStreamMaxVolume(streamType)
        writeBackupData(data, key, ratio.toString())
        soundBackupLogger.onDataBackup(dataType!!)
        Log.i(TAG, "Backup volume type = $key, ratio = $ratio")
    }

    private fun backupSwitchSetting(data: BackupDataOutput, key: String, dataType: String) {
        val controller = prefControllerMap[key]!!.second
        val checked = controller.isAvailable && controller.isChecked
        writeBackupData(data, key, checked.toString())
        soundBackupLogger.onDataBackup(dataType)
        Log.i(TAG, "Backup $key, value = $checked")
    }

    private fun writeBackupData(data: BackupDataOutput, key: String, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        try {
            data.writeEntityHeader(key, bytes.size)
            data.writeEntityData(bytes, bytes.size)
        } catch (e: IOException) {
            Log.e(TAG, "WriteBackupData() is failed for $key", e)
        }
    }

    /** Returns false when headphones, a headset or a Bluetooth audio device is connected. */
    private fun isSpeakerMode(): Boolean =
        audioManager.getDevices(AudioManager.GET_DEVICES_ALL).none {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }

    private fun restoreVolumeRatio(key: String, value: String) {
        val volume = volumeMap[key]
        val dataType = backupKeyMap[key]!!
        val hasChanged =
            try {
                val uri = Settings.System.getUriFor(volume!!.first)!!
                val cursor =
                    context.contentResolver.query(
                        uri,
                        arrayOf(Settings.NameValueTable.NAME),
                        null,
                        null,
                        null,
                    )!!
                cursor.moveToFirst().also { cursor.close() }
            } catch (e: Exception) {
                volumeDataMap[volume!!.second] = SKIPPED to dataType
                soundBackupLogger.onDataRestoreFailure(dataType, e.toString())
                Log.e(TAG, e.toString())
                return
            }
        if (hasChanged || !isSpeakerMode()) {
            volumeDataMap[volume.second] = SKIPPED to dataType
            return
        }
        val ratio = value.toFloat()
        val maxVolume = audioManager.getStreamMaxVolume(volume.second)
        val index = (maxVolume * 1.0f * ratio + 0.5f).toInt()
        volumeDataMap[volume.second] = index to dataType
        Log.i(
            TAG,
            "Construct volumeMap, type = $dataType ratio = $ratio maxVolume $maxVolume" +
                " result = $index.",
        )
    }

    private fun restoreRingerMode(value: String) {
        if (
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.MANUAL_RINGER_TOGGLE_COUNT,
                0,
            ) != 0
        ) {
            restoredRingerMode = SKIPPED
            return
        }
        restoredRingerMode = value.toInt()
        Log.i(TAG, "Construct volumeMap, type = Ringer Mode, value = ${value.toInt()}")
    }

    fun restoreAdaptiveHapticsSettings(key: String, value: String): Boolean {
        val supported =
            when (key) {
                KEY_ADAPTIVE_ALERT -> !isAdaptiveVibrationSupportVendorControl()
                KEY_ADAPTIVE_HAPTICS_V2 -> isAdaptiveVibrationSupportVendorControl()
                else -> false
            }
        if (!supported) {
            Log.i(TAG, "Skip restoring $key because it is not supported on this device.")
            return false
        }
        restoreSwitchSetting(key, value)
        return true
    }

    private fun restoreSwitchSetting(key: String, value: String) {
        val (preferenceKey, controller) = prefControllerMap[key]!!
        val dataType = backupKeyMap[key]!!
        val hasChanged =
            context
                .getSharedPreferences(prefName, Context.MODE_PRIVATE)
                .getBoolean(preferenceKey, false)
        if (!hasChanged && controller.isAvailable) {
            val checked = value.toBoolean()
            controller.setChecked(checked)
            soundBackupLogger.onDataRestore(dataType)
            Log.i(TAG, "Restore $key = $checked")
        } else if (hasChanged) {
            Log.i(TAG, "Skip resting $key because it has changed.")
        } else {
            Log.i(TAG, "Skip resting $key because it's unavailable on this device.")
        }
    }

    /** Restores the volumes and ringer mode together once all of them are read. */
    private fun performRestoreVolumeAndRingerModeIfNeeded() {
        if (hasRestoreVolume) return
        if (restoredRingerMode == NOT_RESTORED || volumeDataMap.size < volumeMap.size) {
            Log.i(
                TAG,
                "Volume and Ringer Mode are not complete. Ringer Mode = $restoredRingerMode" +
                    ", volumeDataMap size = ${volumeDataMap.size}",
            )
            return
        }
        hasRestoreVolume = true
        for ((streamType, volumeData) in volumeDataMap) {
            val (index, dataType) = volumeData
            if (
                (streamType == AudioManager.STREAM_RING ||
                    streamType == AudioManager.STREAM_NOTIFICATION) && restoredRingerMode == SKIPPED
            ) {
                Log.i(TAG, "Skip restoring $dataType because Ringer Mode has changed.")
            } else if (index != SKIPPED) {
                audioManager.setStreamVolume(streamType, index, /* flags= */ 0)
                soundBackupLogger.onDataRestore(dataType)
                Log.i(TAG, "Restore $dataType, value = $index.")
            } else {
                Log.i(
                    TAG,
                    "Skip restoring $dataType because it has changed or not in speaker mode.",
                )
            }
        }
        if (restoredRingerMode != SKIPPED) {
            audioManager.ringerModeInternal = restoredRingerMode
            soundBackupLogger.onDataRestore(SoundSettingEventLogger.TYPE_RINGER_MODE)
            Log.i(TAG, "Restore ringer mode = $restoredRingerMode")
        } else {
            Log.i(TAG, "Skip restoring ringer mode because it has changed.")
        }
    }

    companion object {
        private const val TAG = "SoundSettingsBackup"
        private const val UNUSED_KEY = "unused"
        private const val NOT_RESTORED = -1
        private const val SKIPPED = -2

        private const val KEY_VOLUME_ALARM_RATIO = "key_volume_alarm_ratio"
        private const val KEY_VOLUME_MEDIA_RATIO = "key_volume_media_ratio"
        private const val KEY_VOLUME_CALL_RATIO = "key_volume_call_ratio"
        private const val KEY_VOLUME_RING_RATIO = "key_volume_ring_ratio"
        private const val KEY_VOLUME_NOTIFICATION_RATIO = "key_volume_notification_ratio"
        private const val KEY_RINGER_MODE = "key_ringer_mode"
        private const val KEY_WIRED_HEADPHONES = "key_wired_headphones"
        private const val KEY_SPEAKER_ON = "key_speaker_on"
        private const val KEY_ADAPTIVE_ALERT = "key_adaptive_alert_vibration"
        private const val KEY_ADAPTIVE_HAPTICS_V2 = "adaptive_haptics_v2_enable"

        const val KEY_SPATIAL_AUDIO = "spatial_audio"
        const val KEY_SPATIAL_AUDIO_WIRED_HEADPHONES = "spatial_audio_wired_headphones"
        const val KEY_ADAPTIVE_ALERT_VIBRATION = "vibration_intensity_preference_adaptive_alert"
        const val KEY_ADAPTIVE_VIBRATION = "adaptive_vibration_intensity_preference"

        fun isAdaptiveVibrationSupportVendorControl(): Boolean =
            ActivityThread.currentApplication()!!
                .applicationContext
                .resources
                .getBoolean(R.bool.config_adaptive_alert_vibration_enabled)
    }
}
