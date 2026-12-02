/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleModesIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_UNCATEGORIZED,
            listOf(
                StaticIntent(
                    "Open Do not disturb settings to configure manual rules. The Do Not Disturb screen helps users quiet their device by limiting how they are notified. Typically, notification sounds and vibrations are switched off. Users can customize Do Not Disturb to set exceptions for specific people and apps, and change how notifications are displayed.",
                    "intent:#Intent;action=android.settings.AUTOMATIC_ZEN_RULE_SETTINGS;package=com.android.settings;S.android.provider.extra.AUTOMATIC_ZEN_RULE_ID=MANUAL_RULE;end",
                ),
                StaticIntent(
                    "Open DND Display settings to configure how DND affects the display. This screen allows users to adjust various display settings to match \"Do Not Disturb\" mode by setting the color to grayscale, making the screen dark, and dimming the wallpaper.",
                    "intent:#Intent;action=com.android.settings.DND_DISPLAY_SETTINGS;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Open DND People settings to configure which people can bypass DND",
                    "intent:#Intent;action=com.android.settings.DND_PEOPLE_SETTINGS;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Open DND Calls settings to configure which calls can bypass DND",
                    "intent:#Intent;action=com.android.settings.DND_CALLS_SETTINGS;package=com.android.settings;end",
                ),
            ),
        )
