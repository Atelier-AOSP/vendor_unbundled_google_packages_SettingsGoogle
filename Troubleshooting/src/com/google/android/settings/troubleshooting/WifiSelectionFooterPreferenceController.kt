/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.troubleshooting

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.View
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.widget.FooterPreference

/** "Can't find your Wi-Fi" footer: returns to the caller so it can help find the network. */
class WifiSelectionFooterPreferenceController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus() = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen?) {
        super.displayPreference(screen)
        val footer = screen?.findPreference<FooterPreference>(preferenceKey) ?: return
        footer.setIconVisibility(View.GONE)
        footer.setLearnMoreText(footer.context.getString(R.string.wifi_selection_screen_footer))
        footer.setLearnMoreAction {
            val activity = mContext as? Activity ?: return@setLearnMoreAction
            Log.i(TAG, "onClick")
            activity.setResult(RESULT_CANT_FIND_WIFI)
            activity.finish()
        }
    }

    private companion object {
        const val TAG = "WifiSelectionFooter"
        const val RESULT_CANT_FIND_WIFI = 1
    }
}
