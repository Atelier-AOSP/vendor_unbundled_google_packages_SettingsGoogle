/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.metrics

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.settings.core.instrumentation.SettingsStatsLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences> by
    preferencesDataStore(name = "biometric_data_store")

/**
 * Keeps the setup wizard completion time and the last enroll and unenroll time per modality, and
 * logs BiometricsEnrollmentTimeline with them.
 */
open class BiometricDataStoreRepository(
    context: Context,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val dataStore: DataStore<Preferences> = context.applicationContext.dataStore,
) {
    open val scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)

    private object Keys {
        val SETUP_TIME = longPreferencesKey("setup_complete_timestamp")

        fun enrollKey(modality: Int) = longPreferencesKey("last_enroll_$modality")

        fun unenrollKey(modality: Int) = longPreferencesKey("last_unenroll_$modality")
    }

    open suspend fun recordSetupComplete() {
        dataStore.edit { it[Keys.SETUP_TIME] = System.currentTimeMillis() }
    }

    open suspend fun logEvent(
        modality: Int,
        isEnroll: Boolean,
        userId: Int,
        remainingEnrollCount: Int,
    ) {
        dataStore.edit { preferences ->
            val now = System.currentTimeMillis()
            writeToStatsLog(
                modality,
                if (isEnroll) {
                    SettingsStatsLog.BIOMETRICS_ENROLLMENT_TIMELINE__EVENT_TYPE__ENROLL
                } else {
                    SettingsStatsLog.BIOMETRICS_ENROLLMENT_TIMELINE__EVENT_TYPE__UNENROLL
                },
                now,
                preferences[Keys.SETUP_TIME] ?: 0L,
                preferences[Keys.enrollKey(modality)] ?: 0L,
                preferences[Keys.unenrollKey(modality)] ?: 0L,
                userId,
                remainingEnrollCount,
            )
            if (isEnroll) {
                preferences[Keys.enrollKey(modality)] = now
            } else {
                preferences[Keys.unenrollKey(modality)] = now
            }
        }
    }

    open fun launchLogEvent(
        modality: Int,
        isEnroll: Boolean,
        userId: Int,
        remainingEnrollCount: Int,
    ) {
        scope.launch { logEvent(modality, isEnroll, userId, remainingEnrollCount) }
    }

    private fun writeToStatsLog(
        modality: Int,
        eventType: Int,
        eventTimestamp: Long,
        setupCompleteTimestamp: Long,
        lastEnrollTimestamp: Long,
        lastUnenrollTimestamp: Long,
        userId: Int,
        remainingEnrollCount: Int,
    ) {
        // Stock passes the user id before the remaining count, although the atom declares
        // remaining_enrollment_count (7) before user_id (8).
        SettingsStatsLog.write(
            SettingsStatsLog.BIOMETRICS_ENROLLMENT_TIMELINE,
            modality,
            eventType,
            eventTimestamp,
            setupCompleteTimestamp,
            lastEnrollTimestamp,
            lastUnenrollTimestamp,
            userId,
            remainingEnrollCount,
        )
    }

    companion object {
        @Volatile private var instance: BiometricDataStoreRepository? = null

        @JvmStatic
        fun getInstance(context: Context): BiometricDataStoreRepository =
            instance
                ?: synchronized(this) {
                    instance ?: BiometricDataStoreRepository(context).also { instance = it }
                }

        @JvmStatic
        fun setTestInstance(repository: BiometricDataStoreRepository) {
            instance = repository
        }

        @JvmStatic
        fun resetInstance() {
            instance = null
        }
    }
}
