/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.spa

import android.content.Context
import android.os.Build
import com.android.settings.spa.SettingsSpaEnvironment
import com.android.settings.spa.SpaActivity
import com.android.settingslib.spa.framework.common.SettingsPageProvider
import com.google.android.settings.network.SettingsGoogleNetworkCellularGroupProvider
import com.google.android.settings.spa.app.specialaccess.DebuggingDataAppListProvider
import com.google.android.settings.update.SoftwareUpdatePageProvider

class SettingsGoogleSpaEnvironment(context: Context) : SettingsSpaEnvironment(context) {

    override val browseActivityClass = SpaActivity::class.java

    override fun getTogglePermissionAppListProviders() =
        if (Build.IS_USERDEBUG || Build.IS_ENG) {
            super.getTogglePermissionAppListProviders() + DebuggingDataAppListProvider
        } else {
            super.getTogglePermissionAppListProviders()
        }

    override fun settingsPageProviders() =
        mergeAndPreferLatter(
            super.settingsPageProviders(),
            listOf(SoftwareUpdatePageProvider, SettingsGoogleNetworkCellularGroupProvider()),
        )

    /** Merges the page providers, keeping [preferred] when both have a page of that name. */
    private fun mergeAndPreferLatter(
        providers: List<SettingsPageProvider>,
        preferred: List<SettingsPageProvider>,
    ): List<SettingsPageProvider> = buildList {
        val names = mutableSetOf<String>()
        fun addList(list: List<SettingsPageProvider>) {
            for (provider in list) {
                if (names.add(provider.name)) add(provider)
            }
        }
        addList(preferred)
        addList(providers)
    }
}
