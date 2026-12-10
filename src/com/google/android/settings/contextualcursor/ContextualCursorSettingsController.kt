/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.contextualcursor

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Entry of the Magic Pointer page on the desktop System page. */
class ContextualCursorSettingsController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus() = getContextualCursorAvailability(mContext)
}
