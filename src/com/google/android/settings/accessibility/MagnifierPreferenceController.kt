/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility

import android.content.Context
import androidx.preference.Preference
import com.android.settings.Utils
import com.android.settings.core.BasePreferenceController
import com.google.android.settings.R
import com.google.android.settings.tips.TipsUtils

/** Links to the Magnifier tip in the Tips app while the Magnifier app isn't installed. */
class MagnifierPreferenceController(private val context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int =
        if (
            !magnifierAlreadyInstalled() &&
                TipsUtils.tipsAppEnabled(context) &&
                TipsUtils.tipAvailable(context, MAGNIFIER_TIP_ID)
        ) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }

    override fun getSummary(): CharSequence =
        context.resources.getString(R.string.accessibility_screen_magnifier_summary)

    override fun handlePreferenceTreeClick(preference: Preference?): Boolean {
        if (preference?.key != MAGNIFIER_PREFERENCE_KEY) return false
        context.startActivity(TipsUtils.getTipsDeeplink(context, MAGNIFIER_TIP_ID))
        return true
    }

    private fun magnifierAlreadyInstalled(): Boolean =
        Utils.isPackageEnabled(context, MAGNIFIER_PACKAGE_NAME)

    companion object {
        const val MAGNIFIER_PACKAGE_NAME = "com.google.android.apps.accessibility.magnifier"
        const val MAGNIFIER_PREFERENCE_KEY = "magnifier_preference"
        const val MAGNIFIER_TIP_ID = "tips_magnifier"
    }
}
