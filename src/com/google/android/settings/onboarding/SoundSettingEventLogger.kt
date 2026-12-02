/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.onboarding

import android.app.backup.BackupRestoreEventLogger

/** Logs the sound settings backup and restore events. */
class SoundSettingEventLogger(private val logger: BackupRestoreEventLogger) {

    fun onDataBackup(dataType: String) {
        logger.logItemsBackedUp(dataType, 1)
    }

    fun onDataRestore(dataType: String) {
        logger.logItemsRestored(dataType, 1)
    }

    fun onDataRestoreFailure(dataType: String, error: String) {
        logger.logItemsRestoreFailed(dataType, 1, error)
    }

    companion object {
        val VOLUME_STREAM_TYPE_MEDIA = "sound_settings:volume_stream_type_media"
        val VOLUME_STREAM_TYPE_CALL = "sound_settings:volume_stream_type_call"
        val VOLUME_STREAM_TYPE_RING = "sound_settings:volume_stream_type_ring"
        val VOLUME_STREAM_TYPE_NOTIFICATION = "sound_settings:volume_stream_type_notification"
        val VOLUME_STREAM_TYPE_ALARM = "sound_settings:volume_stream_type_alarm"
        val TYPE_RINGER_MODE = "sound_settings:type_ringer_mode"
        val TYPE_SPATIAL_AUDIO_WIRED_HEADPHONES = "sound_settings:spatial_audio_wired_headphones"
        val TYPE_SPATIAL_AUDIO_SPEAKER_ON = "sound_settings:spatial_audio_speaker_on"
        val TYPE_ADAPTIVE_ALERT_VIBRATION = "sound_settings:adaptive_alert_vibration"
        val TYPE_ADAPTIVE_HAPTICS_V2 = "sound_settings:adaptive_haptics_v2"
    }
}
