/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display

import android.content.Context
import android.content.res.Resources
import android.os.UserHandle
import android.provider.Settings
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settingslib.applications.RecentAppOpsAccess.ANDROID_SYSTEM_PACKAGE_NAME

class HighEmissionFrequencyController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    private val mResources: Resources = context.resources

    override fun getAvailabilityStatus(): Int =
        if (isHighEmissionFrequencySupported()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun isChecked(): Boolean = isHighEmissionFrequencyEnabled()

    override fun setChecked(isChecked: Boolean): Boolean =
        Settings.Secure.putIntForUser(
            mContext.contentResolver,
            Settings.Secure.EM_VALUE,
            if (getAvailabilityStatus() == AVAILABLE && isChecked) {
                EM_VALUE_ENABLED
            } else {
                EM_VALUE_DISABLED
            },
            UserHandle.USER_CURRENT,
        )

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_display

    private fun isHighEmissionFrequencySupported(): Boolean {
        val identifier =
            mResources.getIdentifier(CONFIG_EM_OPTIONS_NAME, "array", ANDROID_SYSTEM_PACKAGE_NAME)
        if (identifier == 0) {
            return false
        }
        val options = mResources.getIntArray(identifier)
        if (options.size < EM_VALUE_REQUIRED_OPTIONS) {
            return false
        }
        return options.size == EM_VALUE_REQUIRED_OPTIONS &&
            options[0] == EM_VALUE_DISABLED &&
            options[1] == EM_VALUE_ENABLED
    }

    private fun isHighEmissionFrequencyEnabled(): Boolean =
        Settings.Secure.getIntForUser(
            mContext.contentResolver,
            Settings.Secure.EM_VALUE,
            EM_VALUE_DISABLED,
            UserHandle.USER_CURRENT,
        ) == EM_VALUE_ENABLED

    companion object {
        private const val TAG = "HighEmissionFrequencyController"
        // Device-specific framework array, absent from AOSP: looked up by name.
        private const val CONFIG_EM_OPTIONS_NAME = "config_availableEMValueOptions"
        private const val EM_VALUE_DISABLED = 0
        private const val EM_VALUE_ENABLED = 1
        private const val EM_VALUE_REQUIRED_OPTIONS = 2
    }
}
