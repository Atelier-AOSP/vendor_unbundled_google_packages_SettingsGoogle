/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleOtherIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_UNCATEGORIZED,
            listOf(
                StaticIntent(
                    "Pair new device: Settings to pair a new Bluetooth device.",
                    "intent:#Intent;action=android.settings.BLUETOOTH_PAIRING_SETTINGS;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Wallpaper & Style: Settings to change the wallpaper and style of the device.",
                    "intent:#Intent;component=com.android.settings/.wallpaper.StyleSuggestionActivity;end",
                ),
                StaticIntent(
                    "Send feedback about this device: Intent to generate a report that you can share with the device manufacturer.",
                    "intent:#Intent;action=android.intent.action.BUG_REPORT;end",
                ),
                StaticIntent(
                    "Ringtone: Settings to select a sound pattern for the device ringtone.",
                    "intent:#Intent;action=com.google.android.settings.RINGTONE_SOUND;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Notification: Settings to select a sound pattern for the device notification.",
                    "intent:#Intent;action=com.google.android.settings.NOTIFICATION_SOUND;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Alarm: Settings to select a sound pattern for the device alarm.",
                    "intent:#Intent;action=com.google.android.settings.ALARM_SOUND;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Now Playing: Enables the ambient, on-device audio recognition feature that automatically identifies background music and displays the song information on the lock screen.",
                    "intent:#Intent;component=com.google.android.as/com.google.intelligence.sense.ambientmusic.AmbientMusicSettingsActivity;end",
                ),
                StaticIntent(
                    "Google: Opens the main Google services settings page for the Google accounts on your device. Contains settings related to GoogleOne storage, Google Play Games, Google Fit, Matter/Threads devices, Connected devices & sharing using your Google account, ads privacy, autofill with google, passkeys & devices, contacts sync, family group & parental controls, personal & device safety, setting up your work profile).",
                    "intent:#Intent;action=com.android.settings.action.IA_SETTINGS;component=com.google.android.gms/.app.settings.GoogleSettingsIALink;end",
                ),
                StaticIntent(
                    "Quick Share",
                    "intent:#Intent;action=com.android.settings.action.IA_SETTINGS;component=com.google.android.gms/.nearby.sharing.main.SettingsMainActivity;end",
                ),
                StaticIntent(
                    "Pixel Launcher 'Home settings' screen (only return if default home app is currently set to Pixel Launcher). Configure launcher features like notification dots, manage app icon behavior, app & home suggestion, search settings, app list appearance & behaviour and setting home screen to landscape mode.",
                    "intent:#Intent;action=android.intent.action.APPLICATION_PREFERENCES;package=com.google.android.apps.nexuslauncher;end",
                ),
                StaticIntent(
                    "Clear calling: Reduces background noise during calls so you can hear clearly.(Works on Pixel 8, Pixel 8a and subsequent models. Requires network connection is fully established.)",
                    "intent:#Intent;action=com.android.settings.action.CLEAR_CALLING;package=com.google.android.apps.pixel.dcservice;end",
                ),
                StaticIntent(
                    "Pixel camera settings.",
                    "intent:#Intent;component=com.google.android.GoogleCamera/com.google.android.apps.camera.settings.activity.CameraGm3SettingsActivity;end",
                ),
            ),
        )
