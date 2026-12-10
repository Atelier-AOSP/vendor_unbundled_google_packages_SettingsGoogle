/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.security

import android.content.Context
import android.os.UserHandle
import android.provider.SearchIndexableResource
import android.provider.Settings
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

/** Toggles unlocking the device with the linked Google account when the LSKF is forgotten. */
@SearchIndexable
class UnlockWithGoogleAccountPreferenceController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    // ???: stock returns a constant here; the condition R8 folded it from is unknown.
    override fun getAvailabilityStatus(): Int = CONDITIONALLY_UNAVAILABLE

    override fun isChecked(): Boolean =
        Settings.Secure.getIntForUser(
            mContext.contentResolver,
            Settings.Secure.LSKF_RECOVERY_ENABLED,
            OFF,
            UserHandle.myUserId(),
        ) == ON

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putIntForUser(
            mContext.contentResolver,
            Settings.Secure.LSKF_RECOVERY_ENABLED,
            if (isChecked) ON else OFF,
            UserHandle.myUserId(),
        )

    override fun isSliceable(): Boolean = false

    override fun getSliceHighlightMenuRes(): Int = 0

    companion object {
        private const val UNLOCK_WITH_GOOGLE_ACCOUNT_KEY = "unlock_with_google_account_toggle"
        private const val ON = 1
        private const val OFF = 0

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER =
            object : BaseSearchIndexProvider() {
                override fun getXmlResourcesToIndex(
                    context: Context,
                    enabled: Boolean,
                ): List<SearchIndexableResource> =
                    listOf(
                        SearchIndexableResource(context).apply {
                            xmlResId = R.xml.safety_center_device_unlock_subpage
                        }
                    )

                override fun getNonIndexableKeys(context: Context): List<String> =
                    super.getNonIndexableKeys(context).toMutableList().apply {
                        add(UNLOCK_WITH_GOOGLE_ACCOUNT_KEY)
                    }

                override fun isPageSearchEnabled(context: Context): Boolean = false
            }
    }
}
