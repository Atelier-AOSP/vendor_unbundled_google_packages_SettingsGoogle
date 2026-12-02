/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.i18n

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.UserManager
import android.util.Log

object EmoneyUtils {
    private const val TAG = "EmoneyUtils"
    private const val EMONEY_PACKAGE = "com.felicanetworks.mfm.main"
    private const val UNKNOWN_VERSION = "Unknown"
    private const val MIN_VERSION = "35.25.12"
    private const val COUNTRY_TYPE_JAPAN = 1

    val EMONEY_INTENT: Intent =
        Intent()
            .setComponent(
                ComponentName(
                    EMONEY_PACKAGE,
                    "com.felicanetworks.mfm.memory_clear.MemoryClearActivity",
                )
            )

    fun isOkAppVersionSufficient(context: Context): Boolean {
        val packageManager = context.packageManager
        if (packageManager.resolveActivity(EMONEY_INTENT, 0) == null) {
            Log.d(TAG, "Intent $EMONEY_INTENT could not be resolved")
            return false
        }
        return try {
            val packageInfo =
                packageManager.getPackageInfo(EMONEY_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            val versionName = packageInfo.versionName ?: UNKNOWN_VERSION
            if (versionName == UNKNOWN_VERSION) {
                Log.i(TAG, "unknown versionName")
                return false
            }
            Log.i(TAG, "versionName: $versionName")
            if (versionName >= MIN_VERSION) {
                true
            } else {
                Log.i(TAG, "Version check failed, versionName $versionName")
                false
            }
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Emoney package not found")
            false
        }
    }

    fun isDeviceInJapan(context: Context): Boolean =
        try {
            val uri =
                Uri.Builder()
                    .scheme("content")
                    .authority("com.google.android.countrydetectionservice.provider")
                    .build()
            val result =
                context.contentResolver.call(
                    uri,
                    "METHOD_GET_COUNTRY",
                    /* arg= */ null,
                    /* extras= */ null,
                )
            val countryType = result?.getInt("COUNTRY_TYPE", 0) ?: 0
            Log.i(TAG, "Result of getting country: $countryType")
            countryType == COUNTRY_TYPE_JAPAN
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "isDeviceInJapan - IllegalArgumentException: $e")
            false
        } catch (e: SecurityException) {
            Log.e(TAG, "isDeviceInJapan - SecurityException: $e")
            false
        }

    fun isAdminUser(context: Context): Boolean =
        (context.getSystemService(Context.USER_SERVICE) as? UserManager)?.isAdminUser ?: false
}
