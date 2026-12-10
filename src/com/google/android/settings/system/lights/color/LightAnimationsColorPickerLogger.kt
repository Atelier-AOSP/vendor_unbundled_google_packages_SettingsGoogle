/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.color

import android.util.StatsEvent
import android.util.StatsLog

/** Logs the light animations color picker events and toggles to Pixel atoms. */
open class LightAnimationsColorPickerLogger {

    open fun logStarted() {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_COLOR_PICKER_EVENT)
                .writeString(LOG_SOURCE)
                .writeInt(COLOR_PICKER_EVENT_STARTED)
                .build()
        )
    }

    open fun logCancelled() {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_COLOR_PICKER_EVENT)
                .writeString(LOG_SOURCE)
                .writeInt(COLOR_PICKER_EVENT_CANCELLED)
                .build()
        )
    }

    open fun logResultOk(color: Int) {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_COLOR_PICKER_EVENT)
                .writeString(LOG_SOURCE)
                .writeInt(COLOR_PICKER_EVENT_RESULT_OK)
                .writeInt(color)
                .build()
        )
    }

    open fun logCallsToggle(enabled: Boolean) {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_SETTING_CHANGED)
                .writeString(LOG_SOURCE)
                .writeInt(SETTING_COLOR_PICKER_CALLS_ENABLED)
                .writeBoolean(enabled)
                .build()
        )
    }

    open fun logMessagesToggle(enabled: Boolean) {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_SETTING_CHANGED)
                .writeString(LOG_SOURCE)
                .writeInt(SETTING_COLOR_PICKER_MESSAGES_ENABLED)
                .writeBoolean(enabled)
                .build()
        )
    }

    private companion object {
        const val LOG_SOURCE = "com.google.android.settings.lights"
        // ???: Pixel atoms 100360 and 100397 and their PixelAtoms enum values are newer than the
        // pixelatoms.proto in this tree; ids and numbers are taken from stock.
        const val ATOM_LIGHT_ANIMATIONS_SETTING_CHANGED = 100360
        const val ATOM_LIGHT_ANIMATIONS_COLOR_PICKER_EVENT = 100397
        const val COLOR_PICKER_EVENT_STARTED = 1
        const val COLOR_PICKER_EVENT_CANCELLED = 2
        const val COLOR_PICKER_EVENT_RESULT_OK = 3
        const val SETTING_COLOR_PICKER_CALLS_ENABLED = 5
        const val SETTING_COLOR_PICKER_MESSAGES_ENABLED = 6
    }
}
