/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.combination.interactor

import android.util.Log
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

interface AccessibilityInteractor {
    val isScreenReaderEnabledFlow: Flow<Boolean>

    fun isScreenReaderEnabled(): Boolean

    fun stopSpeaking()
}

class AccessibilityInteractorImpl(private val accessibilityManager: AccessibilityManager) :
    AccessibilityInteractor {

    override val isScreenReaderEnabledFlow: Flow<Boolean> = callbackFlow {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
            trySend(enabled)
        }
        accessibilityManager.addTouchExplorationStateChangeListener(listener)
        trySend(isScreenReaderEnabled())
        awaitClose { accessibilityManager.removeTouchExplorationStateChangeListener(listener) }
    }

    override fun isScreenReaderEnabled(): Boolean = accessibilityManager.isTouchExplorationEnabled

    override fun stopSpeaking() {
        try {
            accessibilityManager.interrupt()
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Error trying to interrupt when accessibility isn't enabled $e")
        }
    }

    companion object {
        private const val TAG = "AccessibilityInteractor"
    }
}
