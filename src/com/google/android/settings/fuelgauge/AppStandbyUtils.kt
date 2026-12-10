/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge

import android.app.usage.AppStandbyInfo
import android.app.usage.IUsageStatsManager
import android.content.Context
import android.content.pm.ParceledListSlice
import android.os.Bundle
import android.os.ServiceManager
import android.util.Log

/** Changes app standby state for [CommandContentProvider]. */
class AppStandbyUtils
@JvmOverloads
constructor(
    private val context: Context,
    private val usageStatsManager: IUsageStatsManager =
        IUsageStatsManager.Stub.asInterface(ServiceManager.getService(Context.USAGE_STATS_SERVICE)),
) {

    fun setAppStandbyBucket(context: Context, bundle: Bundle) {
        val packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES)
        val bucket = bundle.getInt(EXTRA_STANDBY_BUCKET, -1)
        val userId = bundle.getInt(EXTRA_USER_ID, context.userId)
        if (packageNames.isNullOrEmpty() || bucket < 0) {
            Log.w(TAG, "invalid data in the provided bundle $bundle")
            return
        }
        try {
            val standbyInfos = packageNames.map { AppStandbyInfo(it, bucket) }
            usageStatsManager.setAppStandbyBuckets(ParceledListSlice(standbyInfos), userId)
        } catch (e: Exception) {
            Log.e(TAG, "setAppStandbyBucket() failed for $packageNames", e)
        }
    }

    fun setAppInactive(context: Context, bundle: Bundle) {
        val packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES)
        val inactive = bundle.getBoolean(EXTRA_INACTIVE, false)
        val userId = bundle.getInt(EXTRA_USER_ID, context.userId)
        if (packageNames.isNullOrEmpty()) {
            Log.w(TAG, "invalid data in the provided bundle $bundle")
            return
        }
        for (packageName in packageNames) {
            try {
                usageStatsManager.setAppInactive(packageName, inactive, userId)
            } catch (e: Exception) {
                Log.e(TAG, "setAppInactive() failed for $packageName", e)
            }
        }
    }

    companion object {
        private const val TAG = "AppStandbyUtils"
        private const val EXTRA_PACKAGE_NAMES = "package_names"
        private const val EXTRA_STANDBY_BUCKET = "standby_bucket"
        private const val EXTRA_INACTIVE = "inactive"
        private const val EXTRA_USER_ID = "user_id"
    }
}
