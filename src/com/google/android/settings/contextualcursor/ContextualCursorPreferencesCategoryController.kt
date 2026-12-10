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
import com.android.settings.core.BasePreferenceController

/** Shows the preferences only while Magic Pointer can be used and is turned on. */
class ContextualCursorPreferencesCategoryController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var preference: Preference? = null

    private val settingObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                preference?.let { refresh(it) }
            }
        }

    override fun getAvailabilityStatus(): Int {
        val availability = getContextualCursorAvailability(mContext)
        if (availability != AVAILABLE) return availability
        val isEnabled =
            isDefaultAssistantGemini(mContext) &&
                !isUserUnder13(mContext) &&
                Settings.Secure.getInt(
                    mContext.contentResolver,
                    Settings.Secure.USE_CONTEXTUAL_CURSOR,
                    ON,
                ) == ON
        return if (isEnabled) AVAILABLE else CONDITIONALLY_UNAVAILABLE
    }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let { refresh(it) }
    }

    override fun onStart(owner: LifecycleOwner) {
        preference?.let { refresh(it) }
        val resolver = mContext.contentResolver
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.USE_CONTEXTUAL_CURSOR),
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

    private fun refresh(preference: Preference) {
        preference.isVisible = isAvailable
        updateState(preference)
    }
}
