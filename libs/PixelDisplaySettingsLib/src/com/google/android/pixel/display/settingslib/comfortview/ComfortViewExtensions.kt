/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.pixel.display.settingslib.comfortview

import android.content.Context
import android.database.ContentObserver
import android.hardware.display.ColorDisplayManager
import android.net.Uri
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

// ??? Stock returns a constant true here; the original check (likely a read-only flag) was
// folded away by R8.
fun Context.isComfortViewFlagEnabled(): Boolean = true

fun Context.isComfortViewAvailableInSettings(): Boolean =
    isComfortViewFlagEnabled() and !areAccessibilityTransformsEnabled and isComfortViewAvailable()

fun Context.isComfortViewAvailable(): Boolean =
    resources.getBoolean(com.android.internal.R.bool.config_cv_available)

val Context.areAccessibilityTransformsEnabled: Boolean
    get() = ColorDisplayManager.areAccessibilityTransformsEnabled(this)

fun Context.contentUriChangesFlow(uri: Uri, userId: Int): Flow<Unit> =
    callbackFlow {
            val contentObserver =
                object : ContentObserver(null) {
                    override fun onChange(selfChange: Boolean) {
                        trySend(Unit)
                    }
                }
            contentResolver.registerContentObserver(uri, false, contentObserver, userId)
            trySend(Unit)
            awaitClose { contentResolver.unregisterContentObserver(contentObserver) }
        }
        .conflate()
