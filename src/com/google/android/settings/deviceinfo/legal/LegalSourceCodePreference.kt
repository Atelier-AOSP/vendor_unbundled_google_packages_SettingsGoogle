/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.deviceinfo.legal

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.google.android.settings.R

/** Catalyst version of the open source code entry in Legal information. */
class LegalSourceCodePreference : PreferenceMetadata {
    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.legal_source_code_purpose

    override val title: Int
        get() = R.string.legal_source_code_title

    override val summary: Int
        get() = R.string.legal_source_code_description

    override fun tags(context: Context) = arrayOf(UI_ONLY_PREFERENCE)

    override fun intent(context: Context): Intent? =
        Intent(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setData(Uri.parse(context.getString(R.string.help_url_legal_source_code)))

    companion object {
        const val KEY = "legal_source_code"
    }
}
