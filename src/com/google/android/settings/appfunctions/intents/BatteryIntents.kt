/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleBatteryIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_BATTERY,
            listOf(
                StaticIntent(
                    "Extreme battery saver",
                    "intent:#Intent;action=android.settings.batterysaver.flipendo;package=com.google.android.flipendo;end",
                )
            ),
        )
