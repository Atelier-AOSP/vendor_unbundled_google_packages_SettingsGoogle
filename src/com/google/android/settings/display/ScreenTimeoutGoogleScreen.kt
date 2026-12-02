/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display

import android.content.Context
import com.android.settings.display.ScreenTimeoutScreen
import com.android.settingslib.metadata.PreferenceHierarchy
import kotlinx.coroutines.CoroutineScope

class ScreenTimeoutGoogleScreen : ScreenTimeoutScreen() {

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        super.getPreferenceHierarchy(context, coroutineScope).apply {
            addBefore("adaptive_sleep", AdaptiveTimeoutPreference())
        }
}
