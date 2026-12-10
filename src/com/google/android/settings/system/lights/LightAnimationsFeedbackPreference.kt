/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.content.Context
import android.provider.Settings
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.NoOpKeyedObservable
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.SwitchPreference
import com.android.settingslib.metadata.preferencesapi.Stability
import com.google.android.settings.R
import com.google.android.settings.system.lights.domain.LightAnimationSettingStore
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker

class LightAnimationsFeedbackPreference(private val userId: Int?) :
    SwitchPreference(
        KEY,
        R.string.light_animations_feedback_switch_purpose,
        R.string.light_animations_switch_title,
    ),
    PreferenceAvailabilityProvider {

    override val icon = R.drawable.ic_light_feedback

    override val keywords: Int
        get() = R.string.keywords_light_animations_feedback

    override val sensitivityLevel: Int
        get() = SensitivityLevel.NO_SENSITIVITY

    override val availabilityDescription = "The device must have hardware lights."

    override fun storage(context: Context): KeyValueStore =
        SettingsSecureIntAsBooleanStore(context, KEY, userId)

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(
        context: Context,
        value: Boolean?,
        callingPid: Int,
        callingUid: Int,
    ) = ReadWritePermit.ALLOW

    override fun isAvailable(context: Context) =
        LightAvailabilityChecker(context).hasLightAnimationFeedbackLights()

    override fun getAvailabilityStability() = Stability.STABLE_UNTIL_APK_UPDATE

    private class SettingsSecureIntAsBooleanStore(
        private val context: Context,
        private val settingsKey: String,
        private val userId: Int?,
    ) : NoOpKeyedObservable<String>(), KeyValueStore {

        private val settingStore by lazy { LightAnimationSettingStore(context) }

        private val targetUserId: Int
            get() = userId ?: context.userId

        // Not in the stock dex (R8 drops it there); KeyValueStore requires it.
        override fun contains(key: String) = key == settingsKey

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> getValue(key: String, valueType: Class<T>): T? =
            if (key == settingsKey && valueType == Boolean::class.javaObjectType) {
                settingStore.isLightAnimationFeedbackEnabled(targetUserId) as T
            } else {
                null
            }

        override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
            if (key != settingsKey || valueType != Boolean::class.javaObjectType) return
            settingStore.setLightAnimationFeedbackEnabled(value as? Boolean ?: false, targetUserId)
            context.contentResolver.notifyChange(Settings.Secure.getUriFor(settingsKey), null)
        }
    }

    companion object {
        const val KEY = "light_animation_feedback_enabled"
    }
}
