/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.quicksettings

import com.android.settings.SettingsActivity
import com.google.android.settings.display.comfortfilters.ui.ComfortFiltersFragment

class ComfortFiltersSettingsActivity : SettingsActivity() {
    override fun isValidFragment(fragmentName: String): Boolean =
        ComfortFiltersFragment::class.java.name == fragmentName
}
