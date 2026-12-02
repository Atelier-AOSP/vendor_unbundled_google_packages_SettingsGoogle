/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.spa.app.specialaccess

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import com.android.settingslib.spaprivileged.model.app.AppOps
import com.android.settingslib.spaprivileged.template.app.AppOpPermissionListModel
import com.android.settingslib.spaprivileged.template.app.TogglePermissionAppListProvider
import com.google.android.settings.R

/** Special app access to capture bug reports without consent, on userdebug and eng builds. */
object DebuggingDataAppListProvider : TogglePermissionAppListProvider {
    override val permissionType = "DebuggingData"

    override fun createModel(context: Context) = DebuggingDataListModel(context)
}

class DebuggingDataListModel(context: Context) : AppOpPermissionListModel(context) {
    override val pageTitleResId = R.string.debugging_data_title
    override val switchTitleResId = R.string.permit_debugging_data
    override val footerResId = R.string.allow_debugging_data_description
    override val appOps = AppOps(AppOpsManager.OP_CAPTURE_CONSENTLESS_BUGREPORT_ON_USERDEBUG_BUILD)
    override val permission = Manifest.permission.CAPTURE_CONSENTLESS_BUGREPORT_ON_USERDEBUG_BUILD
}
