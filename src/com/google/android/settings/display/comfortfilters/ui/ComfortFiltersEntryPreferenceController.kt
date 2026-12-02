/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.content.Context
import android.database.ContentObserver
import android.hardware.display.ColorDisplayManager
import android.hardware.display.NightDisplayListener
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.settings.R

class ComfortFiltersEntryPreferenceController(
    private val context: Context,
    private val key: String,
) :
    BasePreferenceController(context, key),
    DefaultLifecycleObserver,
    NightDisplayListener.Callback {

    private val colorDisplayManager = context.getSystemService(ColorDisplayManager::class.java)
    private val nightDisplayListener = NightDisplayListener(context)
    private var preference: Preference? = null

    private val contentObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                preference?.let { updateState(it) }
            }
        }

    override fun getAvailabilityStatus(): Int =
        if (mContext.isComfortViewAvailableInSettings()) AVAILABLE else CONDITIONALLY_UNAVAILABLE

    override fun onResume(owner: LifecycleOwner) {
        context.contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.CV_ENABLED),
            false,
            contentObserver,
        )
        nightDisplayListener.setCallback(this)
    }

    override fun onPause(owner: LifecycleOwner) {
        context.contentResolver.unregisterContentObserver(contentObserver)
        nightDisplayListener.setCallback(null)
    }

    override fun getSummary(): CharSequence = getComfortFiltersSummary()

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let { updateState(it) }
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.summary = summary
    }

    override fun onActivated(activated: Boolean) {
        preference?.let { updateState(it) }
    }

    private fun getComfortFiltersSummary(): String {
        val isComfortViewEnabled =
            Settings.System.getInt(context.contentResolver, Settings.System.CV_ENABLED, 0) == 1
        val isNightLightActivated = colorDisplayManager.isNightDisplayActivated
        return when {
            isComfortViewEnabled && isNightLightActivated ->
                context.getString(R.string.comfort_filters_comfort_view_on_night_light_on_summary)
            isNightLightActivated ->
                context.getString(R.string.comfort_filters_night_light_on_summary)
            isComfortViewEnabled ->
                context.getString(R.string.comfort_filters_comfort_view_on_summary)
            else -> context.getString(R.string.comfort_filters_all_modes_off_summary)
        }
    }
}
