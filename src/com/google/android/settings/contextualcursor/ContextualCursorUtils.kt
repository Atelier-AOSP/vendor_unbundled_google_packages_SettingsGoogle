/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import android.provider.Settings
import com.android.settings.core.BasePreferenceController

internal const val ON = 1
internal const val OFF = 0

private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

// ???: stock returns a constant here; the condition R8 folded it from is unknown.
fun getContextualCursorAvailability(context: Context): Int =
    BasePreferenceController.UNSUPPORTED_ON_DEVICE

fun isDefaultAssistantGemini(context: Context): Boolean =
    Settings.Secure.getString(context.contentResolver, Settings.Secure.ASSISTANT)
        ?.contains(GOOGLE_APP_PACKAGE) ?: false

fun isUserUnder13(context: Context): Boolean =
    Settings.Secure.getInt(
        context.contentResolver,
        Settings.Secure.INELIGIBLE_TO_USE_CONTEXTUAL_CURSOR,
        OFF,
    ) == ON
