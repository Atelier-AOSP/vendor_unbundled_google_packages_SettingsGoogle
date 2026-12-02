/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.deviceinfo.legal

import android.content.Context
import com.android.settings.deviceinfo.legal.LegalSettingsScreen
import com.android.settings.deviceinfo.legal.WallpaperAttributionsPreference
import kotlinx.coroutines.CoroutineScope

class LegalSettingsGoogleScreen : LegalSettingsScreen() {

    override fun getPreferenceHierarchy(context: Context, coroutineScope: CoroutineScope) =
        super.getPreferenceHierarchy(context, coroutineScope).apply {
            addBefore(WallpaperAttributionsPreference.KEY, LegalSourceCodePreference())
        }
}
