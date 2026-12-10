/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.app.settings.SettingsEnums
import android.content.Intent
import android.content.pm.UserInfo
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.android.settings.R as AR
import com.android.settings.dashboard.profileselector.ProfileSelectFragment
import com.android.settings.privatespace.PrivateSpaceMaintainer
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import com.google.android.settings.R

/** Light animations settings with a tab per profile. */
@SearchIndexable
open class LightAnimationsSettingsProfileSelectFragment : ProfileSelectFragment() {

    override fun getMetricsCategory() = SettingsEnums.LIGHT_ANIMATIONS_FRAGMENT

    override fun getFragments(): Array<Fragment> {
        val context = requireContext()
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptyArray()
        val profiles = userManager.getProfiles(UserHandle.myUserId())
        val isPrivateSpaceLocked = PrivateSpaceMaintainer.getInstance(context).isPrivateSpaceLocked
        return profiles
            .filter { !it.isPrivateProfile || !isPrivateSpaceLocked }
            .mapNotNull { buildFragment(it) }
            .toTypedArray()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val view = super.onCreateView(inflater, container, savedInstanceState)!!
        if (getFragments().size <= 1) {
            view.findViewById<View>(AR.id.tabs)?.visibility = View.GONE
        }
        return view
    }

    private fun buildFragment(userInfo: UserInfo): Fragment? {
        val profileType = getProfileType(userInfo) ?: return null
        val arguments = arguments?.deepCopy() ?: Bundle()
        arguments.putInt(ProfileSelectFragment.EXTRA_PROFILE, profileType)
        arguments.putParcelable(Intent.EXTRA_USER, userInfo.userHandle)
        return LightAnimationsSettingsFragment().apply { this.arguments = arguments }
    }

    private fun getProfileType(userInfo: UserInfo): Int? =
        when {
            userInfo.isFull -> ProfileSelectFragment.ProfileType.PERSONAL
            userInfo.isManagedProfile -> ProfileSelectFragment.ProfileType.WORK
            userInfo.isPrivateProfile -> ProfileSelectFragment.ProfileType.PRIVATE
            else -> null
        }

    companion object {
        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER = BaseSearchIndexProvider(R.xml.light_animations_settings)
    }
}
