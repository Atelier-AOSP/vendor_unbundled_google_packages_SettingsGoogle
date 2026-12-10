/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.accounts.AccountManager
import android.content.Context
import android.util.Log
import com.google.android.settings.dawn.proto.MyCommuteOnboardingState
import com.google.protobuf.ExtensionRegistryLite
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OnboardingStateRepository(
    private val appContext: Context,
    private val accountManager: AccountManager = AccountManager.get(appContext),
) {

    suspend fun loadOnboardingState(): MyCommuteOnboardingState =
        withContext(Dispatchers.IO) {
            Log.d(
                TAG,
                "Loading onboarding state from path: " +
                    File(appContext.filesDir, STATE_FILE_NAME).absolutePath,
            )
            try {
                appContext.openFileInput(STATE_FILE_NAME).use { input ->
                    val state =
                        MyCommuteOnboardingState.parseFrom(
                            input,
                            ExtensionRegistryLite.getEmptyRegistry(),
                        )
                    val filteredState = filterExpiredRecords(state)
                    Log.d(
                        TAG,
                        "State loaded. Original size: " +
                            state.completionTimestampsByAccountNameMap.size +
                            ", Filtered size: " +
                            filteredState.completionTimestampsByAccountNameMap.size,
                    )
                    filteredState
                }
            } catch (e: FileNotFoundException) {
                Log.d(TAG, "Onboarding state file not found, returning default instance.")
                MyCommuteOnboardingState.getDefaultInstance()
            } catch (e: IOException) {
                Log.e(TAG, "Error loading onboarding state.", e)
                MyCommuteOnboardingState.getDefaultInstance()
            }
        }

    suspend fun saveOnboardingState(state: MyCommuteOnboardingState) =
        withContext(Dispatchers.IO) {
            try {
                appContext.openFileOutput(STATE_FILE_NAME, Context.MODE_PRIVATE).use { output ->
                    state.writeTo(output)
                    Log.d(TAG, "Onboarding state saved to file.")
                }
            } catch (e: IOException) {
                Log.e(TAG, "Error saving onboarding state", e)
            }
        }

    private fun filterExpiredRecords(state: MyCommuteOnboardingState): MyCommuteOnboardingState {
        val cutoffMillis = System.currentTimeMillis() - TTL_IN_MILLIS
        val records = state.completionTimestampsByAccountNameMap.filterValues { it > cutoffMillis }
        if (records.size == state.completionTimestampsByAccountNameMap.size) {
            return state
        }
        Log.d(
            TAG,
            "Filtered out " +
                (state.completionTimestampsByAccountNameMap.size - records.size) +
                " expired records.",
        )
        return MyCommuteOnboardingState.newBuilder()
            .putAllCompletionTimestampsByAccountName(records)
            .build()
    }

    /**
     * Drops expired records and records of accounts no longer on the device.
     *
     * @return whether the state file was rewritten
     */
    suspend fun performFullCleanup() =
        withContext(Dispatchers.IO) {
            try {
                val state =
                    appContext.openFileInput(STATE_FILE_NAME).use { input ->
                        MyCommuteOnboardingState.parseFrom(
                            input,
                            ExtensionRegistryLite.getEmptyRegistry(),
                        )
                    }
                val originalSize = state.completionTimestampsByAccountNameMap.size
                val filteredState = filterExpiredRecords(state)
                val accountNames =
                    accountManager
                        .getAccountsByType(OnboardingUtils.ACCOUNT_TYPE_GOOGLE)
                        .map { it.name }
                        .toSet()
                val records =
                    filteredState.completionTimestampsByAccountNameMap.filterKeys {
                        it in accountNames
                    }
                if (records.size == originalSize) {
                    Log.d(
                        TAG,
                        "Cleanup: No expired or orphaned records found. No file modification" +
                            " needed.",
                    )
                    return@withContext false
                }
                val newState =
                    MyCommuteOnboardingState.newBuilder()
                        .putAllCompletionTimestampsByAccountName(records)
                        .build()
                try {
                    appContext.openFileOutput(STATE_FILE_NAME, Context.MODE_PRIVATE).use { output ->
                        newState.writeTo(output)
                        Log.d(
                            TAG,
                            "Cleanup: Successfully saved cleaned state. Original size: " +
                                originalSize +
                                ", New size: " +
                                newState.completionTimestampsByAccountNameMap.size,
                        )
                    }
                    true
                } catch (e: IOException) {
                    Log.e(TAG, "Cleanup: Error writing final cleaned state to file.", e)
                    false
                }
            } catch (e: FileNotFoundException) {
                Log.d(TAG, "Cleanup: State file not found. No cleanup needed.")
                false
            } catch (e: IOException) {
                Log.e(TAG, "Cleanup: Failed to read state file.", e)
                false
            }
        }

    companion object {
        private const val TAG = "OnboardingStateRepository"
        private const val STATE_FILE_NAME = "my_commute_onboarding"
        private const val TTL_IN_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}
