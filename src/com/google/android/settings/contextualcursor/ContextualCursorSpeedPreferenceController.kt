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
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.SliderPreferenceController
import com.android.settingslib.widget.SliderPreference

/** Wiggle sensitivity, shown while the mouse entry point is on. */
class ContextualCursorSpeedPreferenceController(context: Context, preferenceKey: String) :
    SliderPreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    private var preference: SliderPreference? = null

    private val settingObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                preference?.let {
                    it.isVisible = isAvailable
                    updateState(it)
                }
            }
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let {
            it.setTickVisible(true)
            it.onPreferenceChangeListener = this
            updateState(it)
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        mContext.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.CONTEXTUAL_CURSOR_MOUSE_ENTRYPOINT),
            false,
            settingObserver,
        )
    }

    override fun onStop(owner: LifecycleOwner) {
        mContext.contentResolver.unregisterContentObserver(settingObserver)
    }

    override fun getAvailabilityStatus(): Int {
        val availability = getContextualCursorAvailability(mContext)
        if (availability != AVAILABLE) return availability
        return if (isMouseEntrypointChecked()) AVAILABLE else CONDITIONALLY_UNAVAILABLE
    }

    private fun isMouseEntrypointChecked() =
        Settings.Secure.getInt(
            mContext.contentResolver,
            Settings.Secure.CONTEXTUAL_CURSOR_MOUSE_ENTRYPOINT,
            OFF,
        ) == ON

    override fun getSliderPosition() =
        Settings.Secure.getInt(mContext.contentResolver, preferenceKey, DEFAULT_CURSOR_SPEED)

    override fun setSliderPosition(position: Int) =
        Settings.Secure.putInt(mContext.contentResolver, preferenceKey, position)

    override fun getMax() = MAX_CURSOR_SPEED

    override fun getMin() = MIN_CURSOR_SPEED

    override fun getSliceHighlightMenuRes() = R.string.menu_key_system

    private companion object {
        const val MIN_CURSOR_SPEED = 0
        const val MAX_CURSOR_SPEED = 3
        const val DEFAULT_CURSOR_SPEED = 2
    }
}
