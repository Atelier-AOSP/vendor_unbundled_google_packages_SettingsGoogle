/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import com.android.settings.SettingsActivity

class LightAnimationsSettingsActivity : SettingsActivity() {

    override fun isValidFragment(fragmentName: String?) =
        fragmentName == LightAnimationsSettingsProfileSelectFragment::class.java.name
}
