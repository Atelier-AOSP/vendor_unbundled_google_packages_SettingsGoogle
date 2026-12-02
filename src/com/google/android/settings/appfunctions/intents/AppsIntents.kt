/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleAppsIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_UNCATEGORIZED,
            listOf(
                StaticIntent(
                    "App permissions: Intent to open the app permissions screen for a specific app. The Intent uri is the following (replace \${package} with the app package name)",
                    "intent:#Intent;action=android.intent.action.MANAGE_APP_PERMISSIONS;S.android.intent.extra.PACKAGE_NAME=\${package};B.hideInfoButton=true;end",
                ),
                StaticIntent(
                    "App screen time: Intent to open the app screen time screen for a specific app. The Intent uri is the following (replace \${package} with the app package name). This screen includes the daily and hourly breakdown of screen time for a particular app.",
                    "intent:#Intent;action=android.settings.APP_USAGE_SETTINGS;S.android.intent.extra.PACKAGE_NAME=\${package};end",
                ),
                StaticIntent(
                    "Unused apps: Settings to manage unused apps.",
                    "intent:#Intent;action=android.intent.action.MANAGE_UNUSED_APPS;end",
                ),
            ),
        )
