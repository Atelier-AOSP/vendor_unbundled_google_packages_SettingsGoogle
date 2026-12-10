/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import android.provider.Settings
import androidx.preference.Preference
import androidx.preference.TwoStatePreference

/** Main switch; forced off when Gemini isn't the assistant or the user is under 13. */
class UseContextualCursorPreferenceController(context: Context, preferenceKey: String) :
    BaseContextualCursorPreferenceController(context, preferenceKey) {

    override fun setChecked(isChecked: Boolean) =
        Settings.Secure.putInt(mContext.contentResolver, preferenceKey, if (isChecked) ON else OFF)

    override fun isChecked() =
        isDefaultAssistantGemini(mContext) && !isUserUnder13(mContext) && super.isChecked()

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        if (isUserUnder13(mContext)) {
            if (super.isChecked()) {
                setChecked(false)
            }
            (preference as? TwoStatePreference)?.isChecked = false
            preference.isEnabled = false
        } else if (!isDefaultAssistantGemini(mContext)) {
            (preference as? TwoStatePreference)?.isChecked = false
            preference.isEnabled = false
        }
    }
}
