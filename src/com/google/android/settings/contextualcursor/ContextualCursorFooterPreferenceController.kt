/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.android.settings.utils.AnnotationSpan
import com.android.settingslib.HelpUtils
import com.android.settingslib.widget.FooterPreference
import com.google.android.settings.R

/** Explains why Magic Pointer can't be used: an under-13 account or another assistant. */
class ContextualCursorFooterPreferenceController(context: Context, preferenceKey: String) :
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
        if (isUserUnder13(mContext)) return AVAILABLE
        return if (!isDefaultAssistantGemini(mContext)) AVAILABLE else CONDITIONALLY_UNAVAILABLE
    }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        preference?.let { refresh(it) }
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        (preference as? FooterPreference)?.setIconVisibility(View.GONE)
        if (isUserUnder13(mContext)) {
            val helpUrl = mContext.getString(R.string.help_url_magic_pointer)
            val linkInfo =
                AnnotationSpan.LinkInfo(
                    mContext,
                    ANNOTATION_URL,
                    HelpUtils.getHelpIntent(mContext, helpUrl, mContext.javaClass.name),
                )
            preference.title =
                linkify(mContext.getText(R.string.contextual_cursor_footer_u13_text), linkInfo)
            return
        }
        val linkInfo =
            AnnotationSpan.LinkInfo(
                mContext,
                ANNOTATION_URL,
                Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            )
        preference.title =
            linkify(mContext.getText(R.string.contextual_cursor_footer_text), linkInfo)
    }

    override fun onStart(owner: LifecycleOwner) {
        preference?.let { refresh(it) }
        val resolver = mContext.contentResolver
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

    private fun linkify(text: CharSequence, linkInfo: AnnotationSpan.LinkInfo): CharSequence =
        if (linkInfo.isActionable) {
            AnnotationSpan.linkify(text, linkInfo)
        } else {
            AnnotationSpan.textWithoutLink(text)
        }

    private companion object {
        const val ANNOTATION_URL = "url"
    }
}
