/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleNotificationsIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_NOTIFICATIONS,
            listOf(
                StaticIntent(
                    "Notifications: Settings to manage and customize notifications.",
                    "intent:#Intent;action=android.settings.NOTIFICATION_SETTINGS;package=com.android.settings;end",
                ),
                StaticIntent(
                    "Notification history: Settings to see the history of notifications received.",
                    "intent:#Intent;action=android.settings.NOTIFICATION_HISTORY;package=com.android.settings;end",
                ),
            ),
        )
