/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings

import com.android.settings.SettingsActivity
import com.google.android.settings.system.GoogleResetDashboardFragment

class GoogleResetDashboardActivity : SettingsActivity() {

    override fun isValidFragment(fragmentName: String) =
        GoogleResetDashboardFragment::class.java.name == fragmentName
}
