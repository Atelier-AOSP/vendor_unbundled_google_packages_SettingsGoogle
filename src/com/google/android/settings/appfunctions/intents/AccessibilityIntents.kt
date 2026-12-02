/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleAccessibilityIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_UNCATEGORIZED,
            listOf(
                StaticIntent(
                    "Live Caption: Accessibility feature that automatically captions media.",
                    "intent:#Intent;action=com.android.settings.action.live_caption;package=com.google.android.as;end",
                ),
                StaticIntent(
                    "Simple View: Accessibility settings to change display appearance.",
                    "intent:#Intent;action=com.google.android.settings.matcha.ACCESSIBILITY_APPEARANCE_SETTINGS;package=com.android.settings;end",
                ),
            ),
        )
