/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.tips

import android.content.Context
import android.util.Log
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.widget.ButtonPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Shows a button that opens the Tips bottom sheet for [tipId], if Tips provides one. */
abstract class TipsButtonPreferenceController(
    private val context: Context,
    preferenceKey: String,
    private val tipId: String,
) : BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val buttonPreference = screen.findPreference<ButtonPreference>(preferenceKey) ?: return
        buttonPreference.isVisible = false
        // Stock also updates the preference from the IO dispatcher.
        CoroutineScope(Dispatchers.IO).launch {
            val intent = TipsUtils.getIntentForTipsBottomSheet(context, tipId)
            if (intent == null) {
                Log.w(TAG, "intent for $tipId is null")
            } else {
                buttonPreference.setOnClickListener {
                    buttonPreference.context.startActivity(intent)
                }
                buttonPreference.isVisible = true
            }
        }
    }

    companion object {
        private const val TAG = "TipsButtonPreferenceController"
    }
}
