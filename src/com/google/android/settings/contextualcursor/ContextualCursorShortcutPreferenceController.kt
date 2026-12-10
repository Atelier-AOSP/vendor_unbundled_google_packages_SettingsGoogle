/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import android.util.TypedValue
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.google.android.settings.R

/**
 * Keyboard shortcut entry. Its summary shows the Google key cap in place of the action key, and a
 * tap opens the keyboard shortcuts helper.
 */
class ContextualCursorShortcutPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus() = getContextualCursorAvailability(mContext)

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        screen.findPreference<Preference>(preferenceKey)?.summary = summary
    }

    override fun getSummary(): CharSequence {
        val text = mContext.getText(R.string.contextual_cursor_shortcut_summary)
        val keycap =
            runCatching { mContext.getDrawable(R.drawable.ic_google_keycap) }.getOrNull()
                ?: runCatching { mContext.getDrawable(R.drawable.ic_logo_google) }.getOrNull()
        if (keycap != null) {
            runCatching {
                val metrics = mContext.resources.displayMetrics
                val width =
                    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, KEYCAP_WIDTH_DP, metrics)
                val height =
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        KEYCAP_HEIGHT_DP,
                        metrics,
                    )
                keycap.setBounds(0, 0, width.toInt(), height.toInt())
                val builder = SpannableStringBuilder(text)
                val (start, length) =
                    if (builder.contains(ACTION_KEY, ignoreCase = true)) {
                        builder.indexOf(ACTION_KEY, ignoreCase = true) to ACTION_KEY.length
                    } else {
                        val plusIndex = builder.indexOf(KEY_SEPARATOR)
                        if (plusIndex > 0) {
                            0 to builder.substring(0, plusIndex).trim().length
                        } else {
                            -1 to 0
                        }
                    }
                if (start != -1 && length > 0) {
                    builder.replace(start, start + length, " ")
                    builder.setSpan(
                        ImageSpan(keycap),
                        start,
                        start + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    return builder
                }
            }
        }
        return text
    }

    override fun updateState(preference: Preference?) {
        super.updateState(preference)
        preference?.summary = summary
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preferenceKey == preference.key) {
            findActivity()?.requestShowKeyboardShortcuts()
            return true
        }
        return super.handlePreferenceTreeClick(preference)
    }

    private fun findActivity(): Activity? {
        var context = mContext
        while (context is ContextWrapper) {
            if (context is Activity) return context
            context = context.baseContext
        }
        return null
    }

    private companion object {
        const val ACTION_KEY = "Action"
        const val KEY_SEPARATOR = "+"
        const val KEYCAP_WIDTH_DP = 22f
        const val KEYCAP_HEIGHT_DP = 16f
    }
}
