/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

/** Toggle backed by the Settings.Secure key of the same name, usable only with Gemini. */
abstract class BaseContextualCursorPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var preference: Preference? = null

    private val settingObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                preference?.let { updateState(it) }
            }
        }

    override fun getAvailabilityStatus() = getContextualCursorAvailability(mContext)

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
    }

    override fun onStart(owner: LifecycleOwner) {
        val resolver = mContext.contentResolver
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(preferenceKey),
            false,
            settingObserver,
        )
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ASSISTANT),
            false,
            settingObserver,
        )
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.INELIGIBLE_TO_USE_CONTEXTUAL_CURSOR),
            false,
            settingObserver,
        )
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(settingObserver)
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = isDefaultAssistantGemini(mContext) && !isUserUnder13(mContext)
    }

    override fun isChecked() =
        Settings.Secure.getInt(mContext.contentResolver, preferenceKey, ON) == ON

    override fun isSliceable() = false

    override fun getSliceHighlightMenuRes() = R.string.menu_key_system
}
