/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.sound

import android.media.RingtoneManager
import android.os.Bundle
import android.os.UserHandle
import androidx.annotation.StringRes
import com.android.settings.DefaultRingtonePreference
import com.android.settings.SettingsActivity
import com.google.android.settings.R

/** Opens the ringtone picker of the given type directly, then finishes. */
abstract class SoundPatternTrampolineActivity(
    private val ringtoneType: Int,
    @StringRes private val titleId: Int,
) : SettingsActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        val preference = DefaultRingtonePreference(this, null)
        preference.title = getText(titleId)
        preference.ringtoneType = ringtoneType
        preference.onPrepareRingtonePickerIntent(preference.intent)
        startActivityForResultAsUser(
            preference.intent!!,
            REQUEST_CODE_RINGTONE_PICKER,
            UserHandle.of(preference.userId),
        )
        finish()
    }

    companion object {
        private const val REQUEST_CODE_RINGTONE_PICKER = 200
    }
}

class RingtoneSoundTrampoline :
    SoundPatternTrampolineActivity(RingtoneManager.TYPE_RINGTONE, R.string.phone_ringtone_title)

class NotificationSoundTrampoline :
    SoundPatternTrampolineActivity(
        RingtoneManager.TYPE_NOTIFICATION,
        R.string.phone_notification_title,
    )

class AlarmSoundTrampoline :
    SoundPatternTrampolineActivity(RingtoneManager.TYPE_ALARM, R.string.phone_alarm_title)
