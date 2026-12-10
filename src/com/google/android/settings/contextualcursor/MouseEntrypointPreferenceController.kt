/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import android.provider.Settings

/** "Wiggle your cursor" switch; turning it on also turns on the main switch. */
class MouseEntrypointPreferenceController(context: Context, preferenceKey: String) :
    BaseContextualCursorPreferenceController(context, preferenceKey) {

    override fun isChecked() =
        Settings.Secure.getInt(mContext.contentResolver, preferenceKey, OFF) == ON

    override fun setChecked(isChecked: Boolean): Boolean {
        if (isChecked) {
            Settings.Secure.putInt(
                mContext.contentResolver,
                Settings.Secure.USE_CONTEXTUAL_CURSOR,
                ON,
            )
        }
        return Settings.Secure.putInt(
            mContext.contentResolver,
            preferenceKey,
            if (isChecked) ON else OFF,
        )
    }
}
