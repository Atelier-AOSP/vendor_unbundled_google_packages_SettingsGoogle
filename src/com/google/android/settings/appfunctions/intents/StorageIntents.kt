/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.appfunctions.intents

import com.android.settings.appfunctions.DeviceStateAppFunctionType
import com.android.settings.appfunctions.executors.StaticIntent
import com.android.settings.appfunctions.executors.StaticIntents

val googleStorageIntents: StaticIntents
    get() =
        StaticIntents(
            DeviceStateAppFunctionType.GET_STORAGE,
            listOf(
                StaticIntent(
                    "Free up space",
                    "intent:#Intent;action=android.os.storage.action.MANAGE_STORAGE;end",
                )
            ),
        )
