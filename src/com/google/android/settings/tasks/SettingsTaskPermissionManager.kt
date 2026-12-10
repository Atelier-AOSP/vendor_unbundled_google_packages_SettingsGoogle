/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.tasks

import android.content.Context
import com.android.onboarding.tasks.security.TaskPermissionManager
import com.google.android.setupcompat.partnerconfig.PartnerConfigHelper

/** Lets only the setup wizard run the Settings onboarding tasks. */
class SettingsTaskPermissionManager : TaskPermissionManager() {
    override fun isCallerAuthorized(context: Context, callerPackageNames: Set<String>) =
        PartnerConfigHelper.SUW_PACKAGE_NAME in callerPackageNames
}
