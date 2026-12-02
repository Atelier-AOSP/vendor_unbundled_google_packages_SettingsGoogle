/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleSecurityIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_UNCATEGORIZED,
            listOf(
                StaticIntent(
                    "Find Hub (Find My Device): Settings to locate, lock, or erase a lost device.",
                    "intent:#Intent;action=android.intent.action.MAIN;component=com.google.android.gms/.mdm.settings.FindMyDeviceSettingsActivity;end",
                ),
                StaticIntent(
                    "Google Play Protect: Settings to scan apps for malware and harmful behavior.",
                    "intent://play.google.com/protect/home#Intent;scheme=https;package=com.android.vending;end",
                ),
                StaticIntent(
                    "Ads privacy control: Settings to control your advertising preferences.",
                    "intent:#Intent;action=com.google.android.gms.adsidentity.ACTION_ADS_IDENTITY_SETTINGS;package=com.google.android.gms;end",
                ),
            ),
        )
