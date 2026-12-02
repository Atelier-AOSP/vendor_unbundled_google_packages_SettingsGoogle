/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system

import android.content.Context
import com.android.settings.system.ResetDashboardFragment
import com.google.android.settings.emoney.EmoneyPreferenceController

class GoogleResetDashboardFragment : ResetDashboardFragment() {

    override fun onAttach(context: Context) {
        super.onAttach(context)
        use(EmoneyPreferenceController::class.java)?.setFragment(this)
    }
}
