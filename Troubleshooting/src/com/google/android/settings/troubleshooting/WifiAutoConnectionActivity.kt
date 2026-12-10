/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.troubleshooting

import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.android.settings.SettingsActivity

class WifiAutoConnectionActivity : SettingsActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "onCreate: called by $callingPackage")
        if (!TroubleshootingPermissionHelper.isCallerAuthorized(this)) {
            Log.e(TAG, "Caller is not authorized. Finishing activity.")
            finish()
        }
    }

    override fun getIntent(): Intent =
        super.getIntent().apply {
            putExtra(EXTRA_SHOW_FRAGMENT, WifiAutoConnectionFragment::class.java.name)
        }

    override fun isValidFragment(fragmentName: String?) = true

    private companion object {
        const val TAG = "WifiAutoConnectionActivity"
    }
}
