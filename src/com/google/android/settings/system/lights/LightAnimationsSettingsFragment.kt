/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import com.android.settings.dashboard.DashboardFragment
import com.google.android.settings.R

/** Light animations settings of the user passed in [Intent.EXTRA_USER]. */
class LightAnimationsSettingsFragment : DashboardFragment() {

    override fun getMetricsCategory() = SettingsEnums.LIGHT_ANIMATIONS_FRAGMENT

    override fun onAttach(context: Context) {
        super.onAttach(context)
        setUserHandle()
    }

    private fun setUserHandle() {
        val userHandle = arguments?.getParcelable(Intent.EXTRA_USER, UserHandle::class.java)
        use(LightAnimationsSwitchController::class.java)?.setUserHandle(userHandle)
        use(LightAnimationsFeedbackController::class.java)?.setUserHandle(userHandle)
        use(LightAnimationsFavoriteCallsController::class.java)?.setUserHandle(userHandle)
        use(LightAnimationsFavoriteMessagesController::class.java)?.setUserHandle(userHandle)
    }

    override fun getPreferenceScreenResId() = R.xml.light_animations_settings

    override fun getLogTag() = TAG

    companion object {
        private const val TAG = "LightAnimationsSettings"
    }
}
