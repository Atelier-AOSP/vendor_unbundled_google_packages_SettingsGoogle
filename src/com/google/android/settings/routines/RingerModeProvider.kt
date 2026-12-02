/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.routines

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.android.settings.R

/** Lets Settings Intelligence read and set the internal ringer mode for Routines. */
class RingerModeProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        Log.d(TAG, "RingerModeProvider has started.")
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val result = Bundle()
        val context = requireContext()
        val trustedPackage = context.getString(R.string.config_settingsintelligence_package_name)
        val caller = callingPackage
        if (caller == null || caller != trustedPackage) {
            Log.w(TAG, "Rejected call from untrusted package: $caller")
            result.putInt(KEY_ERROR_CODE, ERROR_UNTRUSTED_PACKAGE)
            return result
        }
        if (!isPreinstalledApp(context, caller)) {
            Log.w(TAG, "Rejected call from non-preinstalled package: $caller")
            result.putInt(KEY_ERROR_CODE, ERROR_NOT_PREINSTALLED)
            return result
        }
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager == null) {
            Log.e(TAG, "Could not get AudioManager service.")
            result.putInt(KEY_ERROR_CODE, ERROR_NO_AUDIO_MANAGER)
            return result
        }
        try {
            when (method) {
                METHOD_SET_RINGER_MODE_INTERNAL -> {
                    if (extras != null && extras.containsKey(KEY_RINGER_MODE)) {
                        val ringerMode = extras.getInt(KEY_RINGER_MODE)
                        Log.i(TAG, "Setting ringer mode to: $ringerMode")
                        audioManager.ringerModeInternal = ringerMode
                        result.putInt(KEY_ERROR_CODE, ERROR_NONE)
                    } else {
                        Log.w(TAG, "Ringer mode value not provided.")
                        result.putInt(KEY_ERROR_CODE, ERROR_MISSING_RINGER_MODE)
                    }
                }
                METHOD_GET_RINGER_MODE_INTERNAL -> {
                    val ringerMode = audioManager.ringerModeInternal
                    Log.i(TAG, "Current ringer mode is: $ringerMode")
                    result.putInt(KEY_RINGER_MODE, ringerMode)
                    result.putInt(KEY_ERROR_CODE, ERROR_NONE)
                }
                else -> {
                    Log.w(TAG, "Unrecognized call method: $method")
                    result.putInt(KEY_ERROR_CODE, ERROR_UNKNOWN_METHOD)
                }
            }
        } catch (e: RuntimeException) {
            Log.e(TAG, "RuntimeException occurred while calling AudioManager API.", e)
            result.putInt(KEY_ERROR_CODE, ERROR_AUDIO_MANAGER_EXCEPTION)
        }
        return result
    }

    private fun isPreinstalledApp(context: Context, packageName: String): Boolean =
        try {
            val applicationInfo = context.packageManager.getApplicationInfo(packageName, 0)
            applicationInfo.flags and
                (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "PackageName not found for $packageName", e)
            false
        }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = throw UnsupportedOperationException("Query operation is not supported.")

    override fun getType(uri: Uri): String =
        throw UnsupportedOperationException("getType is not supported.")

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException("Insert operation is not supported.")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Delete operation is not supported.")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Update operation is not supported.")

    companion object {
        private const val TAG = "RingerModeProvider"
        private const val METHOD_SET_RINGER_MODE_INTERNAL = "setRingerModeInternal"
        private const val METHOD_GET_RINGER_MODE_INTERNAL = "getRingerModeInternal"
        private const val KEY_RINGER_MODE = "ringerMode"
        private const val KEY_ERROR_CODE = "errorCode"

        // R8 inlined the error codes; the names are reconstructed.
        private const val ERROR_NONE = 0
        private const val ERROR_UNTRUSTED_PACKAGE = 1
        private const val ERROR_NOT_PREINSTALLED = 2
        private const val ERROR_NO_AUDIO_MANAGER = 3
        private const val ERROR_MISSING_RINGER_MODE = 4
        private const val ERROR_UNKNOWN_METHOD = 5
        private const val ERROR_AUDIO_MANAGER_EXCEPTION = 6
    }
}
