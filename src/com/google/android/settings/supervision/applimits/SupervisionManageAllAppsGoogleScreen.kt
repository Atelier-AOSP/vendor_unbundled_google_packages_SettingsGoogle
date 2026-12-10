/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.supervision.applimits

import android.app.supervision.PackageUsagePolicy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import com.android.settings.CatalystFragment
import com.android.settings.supervision.applimits.view.AppLimitPreference
import com.android.settings.supervision.applimits.view.SupervisionManageAllAppsScreen
import com.android.settings.supervision.applimits.viewmodel.ManageAllAppsViewModel
import com.android.settingslib.metadata.PreferenceLifecycleContext
import com.google.android.settings.R
import com.google.android.settings.utils.DesktopSettingsUtils
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Supervision app limits, marking the TWA apps whose time counts as Chrome time. */
open class SupervisionManageAllAppsGoogleScreen : SupervisionManageAllAppsScreen() {

    override fun onCreate(context: PreferenceLifecycleContext) {
        super.onCreate(context)
        if (!isContainer(context)) return
        if (!DesktopSettingsUtils.shouldShowTwaAppLimitsWarning(context)) return
        val preferenceGroup =
            context.findPreference<PreferenceGroup>(INSTALLED_APPS_GROUP) ?: return
        val fragment = context.lifecycleOwner as? CatalystFragment ?: return
        val viewModel = ViewModelProvider(fragment).get(ManageAllAppsViewModel::class.java)
        context.lifecycleScope.launch {
            fragment.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.sortedApps, viewModel.sortOption) { apps, sortOption ->
                        apps to sortOption
                    }
                    .collect { (apps, sortOption) ->
                        if (sortOption == ManageAllAppsViewModel.SortOption.RECENTLY_INSTALLED) {
                            return@collect
                        }
                        apps
                            .filter {
                                it.packageName in TWA_PACKAGES &&
                                    it.policy?.type != PackageUsagePolicy.TYPE_BLOCKED
                            }
                            .forEach {
                                val preference =
                                    preferenceGroup.findPreference<Preference>(it.packageName)
                                (preference as? AppLimitPreference)?.summary =
                                    context.getString(R.string.supervision_twa_warning)
                            }
                    }
            }
        }
    }

    companion object {
        private const val INSTALLED_APPS_GROUP = "installed_apps_group"

        val TWA_PACKAGES =
            setOf("com.google.android.youtube", "com.google.android.apps.youtube.music")
    }
}
