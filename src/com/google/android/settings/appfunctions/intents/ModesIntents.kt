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
