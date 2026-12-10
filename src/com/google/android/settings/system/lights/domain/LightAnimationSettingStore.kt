/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.domain

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import android.util.StatsEvent
import android.util.StatsLog

/**
 * Stores the light animation settings of a user. Turning the main switch off saves and turns off
 * the sub-settings, turning it back on restores them.
 */
class LightAnimationSettingStore(private val context: Context) {

    fun isMainSwitchEnabled(userId: Int): Boolean =
        getSharedPreferences(userId).getBoolean(KEY_MAIN_SWITCH, true)

    fun setMainSwitchEnabled(enabled: Boolean, userId: Int): Boolean {
        if (!enabled) saveAndDisableSubSettings(userId)
        getSharedPreferences(userId).edit().putBoolean(KEY_MAIN_SWITCH, enabled).apply()
        if (enabled) restoreSubSettings(userId)
        logSettingChange(SETTING_MAIN_SWITCH_ENABLED, enabled)
        return true
    }

    fun isLightAnimationFeedbackEnabled(userId: Int): Boolean =
        if (isMainSwitchEnabled(userId)) {
            Settings.Secure.getIntForUser(context.contentResolver, KEY_FEEDBACK, ON, userId) == ON
        } else {
            getSharedPreferences(userId).getBoolean(KEY_FEEDBACK_PREVIOUS, true)
        }

    fun setLightAnimationFeedbackEnabled(enabled: Boolean, userId: Int): Boolean {
        val result =
            Settings.Secure.putIntForUser(
                context.contentResolver,
                KEY_FEEDBACK,
                if (enabled) ON else OFF,
                userId,
            )
        if (result) logSettingChange(SETTING_ORBIT_ENABLED, enabled)
        return result
    }

    fun isFavoriteCallsEnabled(userId: Int): Boolean =
        if (isMainSwitchEnabled(userId)) {
            Settings.Secure.getIntForUser(
                context.contentResolver,
                KEY_FAVORITE_CALLS,
                ON,
                userId,
            ) == ON
        } else {
            getSharedPreferences(userId).getBoolean(KEY_FAVORITE_CALLS_PREVIOUS, true)
        }

    fun setFavoriteCallsEnabled(enabled: Boolean, userId: Int): Boolean {
        val result =
            Settings.Secure.putIntForUser(
                context.contentResolver,
                KEY_FAVORITE_CALLS,
                if (enabled) ON else OFF,
                userId,
            )
        if (result) logSettingChange(SETTING_FAVORITE_CALLS_ENABLED, enabled)
        return result
    }

    fun isFavoriteMessagesEnabled(userId: Int): Boolean =
        if (isMainSwitchEnabled(userId)) {
            Settings.Secure.getIntForUser(
                context.contentResolver,
                KEY_FAVORITE_MESSAGES,
                OFF,
                userId,
            ) == ON
        } else {
            getSharedPreferences(userId).getBoolean(KEY_FAVORITE_MESSAGES_PREVIOUS, false)
        }

    fun setFavoriteMessagesEnabled(enabled: Boolean, userId: Int): Boolean {
        val result =
            Settings.Secure.putIntForUser(
                context.contentResolver,
                KEY_FAVORITE_MESSAGES,
                if (enabled) ON else OFF,
                userId,
            )
        if (result) logSettingChange(SETTING_FAVORITE_MESSAGES_ENABLED, enabled)
        return result
    }

    private fun saveAndDisableSubSettings(userId: Int) {
        getSharedPreferences(userId)
            .edit()
            .putBoolean(KEY_FEEDBACK_PREVIOUS, isLightAnimationFeedbackEnabled(userId))
            .putBoolean(KEY_FAVORITE_CALLS_PREVIOUS, isFavoriteCallsEnabled(userId))
            .putBoolean(KEY_FAVORITE_MESSAGES_PREVIOUS, isFavoriteMessagesEnabled(userId))
            .apply()
        setFavoriteMessagesEnabled(false, userId)
        setLightAnimationFeedbackEnabled(false, userId)
        setFavoriteCallsEnabled(false, userId)
    }

    private fun restoreSubSettings(userId: Int) {
        val sharedPreferences = getSharedPreferences(userId)
        setLightAnimationFeedbackEnabled(
            sharedPreferences.getBoolean(KEY_FEEDBACK_PREVIOUS, true),
            userId,
        )
        setFavoriteCallsEnabled(
            sharedPreferences.getBoolean(KEY_FAVORITE_CALLS_PREVIOUS, true),
            userId,
        )
        setFavoriteMessagesEnabled(
            sharedPreferences.getBoolean(KEY_FAVORITE_MESSAGES_PREVIOUS, false),
            userId,
        )
    }

    private fun getSharedPreferences(userId: Int): SharedPreferences {
        val name = if (context.user.identifier == userId) PREFS_NAME else "${PREFS_NAME}_$userId"
        return context.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

    private fun logSettingChange(settingKey: Int, enabled: Boolean) {
        StatsLog.write(
            StatsEvent.newBuilder()
                .setAtomId(ATOM_LIGHT_ANIMATIONS_SETTING_CHANGED)
                .writeString(LOG_SOURCE)
                .writeInt(settingKey)
                .writeBoolean(enabled)
                .build()
        )
    }

    companion object {
        private const val PREFS_NAME = "light_animation_settings"
        private const val KEY_MAIN_SWITCH = "light_animation_main_switch"
        private const val KEY_FEEDBACK = "light_animation_feedback_enabled"
        private const val KEY_FAVORITE_CALLS = "light_animation_favorite_calls_enabled"
        private const val KEY_FAVORITE_MESSAGES = "light_animation_favorite_messages_enabled"
        private const val KEY_FEEDBACK_PREVIOUS = "$KEY_FEEDBACK.previous"
        private const val KEY_FAVORITE_CALLS_PREVIOUS = "$KEY_FAVORITE_CALLS.previous"
        private const val KEY_FAVORITE_MESSAGES_PREVIOUS =
            "light_animation_favorite_message_enabled.previous"
        private const val ON = 1
        private const val OFF = 0

        private const val LOG_SOURCE = "com.google.android.settings.lights"
        // ???: Pixel atom 100360 and its PixelAtoms.LightAnimationsSettingKey values are newer
        // than the pixelatoms.proto in this tree; ids and numbers are taken from stock.
        private const val ATOM_LIGHT_ANIMATIONS_SETTING_CHANGED = 100360
        private const val SETTING_ORBIT_ENABLED = 1
        private const val SETTING_FAVORITE_CALLS_ENABLED = 2
        private const val SETTING_MAIN_SWITCH_ENABLED = 3
        private const val SETTING_FAVORITE_MESSAGES_ENABLED = 4
    }
}
