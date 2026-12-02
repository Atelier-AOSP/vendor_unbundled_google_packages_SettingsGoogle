/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display

import android.content.Context
import com.android.settings.R as AR
import com.android.settings.display.DisplayScreen
import com.android.settings.dream.ScreensaverScreen
import com.android.settingslib.metadata.PreferenceCategory
import com.android.settingslib.metadata.PreferenceHierarchy
import com.google.android.settings.R
import com.google.android.settings.touch.TouchSensitivityScreen
import kotlinx.coroutines.CoroutineScope

class DisplayGoogleScreen : DisplayScreen() {

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy =
        super.getPreferenceHierarchy(context, coroutineScope).apply {
            -ScreensaverScreen.KEY
            onGroup("category_key_appearance") { +ScreensaverScreen.KEY }
            +PreferenceCategory(
                "category_touch",
                AR.string.category_touch_purpose,
                R.string.touch_category_title,
            ) order -160 +=
                {
                    +TouchSensitivityScreen.KEY
                }
        }
}
