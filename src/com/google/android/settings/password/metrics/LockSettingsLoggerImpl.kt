/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.password.metrics

import android.util.proto.ProtoOutputStream
import android.util.proto.ProtoStream
import com.android.settings.biometrics.metrics.OnboardingScreenInfoEvent
import com.android.settings.core.instrumentation.SettingsStatsLog
import com.android.settings.password.metrics.LockSettingsLogger
import com.android.settings.password.metrics.LockSettingsOnboardingEvent

class LockSettingsLoggerImpl : LockSettingsLogger {

    override fun logSettingsLskfOnboarding(event: LockSettingsOnboardingEvent) {
        val protoOutputStream = ProtoOutputStream()
        for (screenInfo in event.screenInfos) {
            addScreenInfosToProto(protoOutputStream, screenInfo)
        }
        SettingsStatsLog.write(
            SettingsStatsLog.SETTINGS_LSKF_ONBOARDING,
            event.initialCredentialType,
            event.newCredentialType,
            event.fromSource,
            event.userId,
            event.duration,
            event.resultCode,
            protoOutputStream.bytes,
        )
    }

    private fun addScreenInfosToProto(
        protoOutputStream: ProtoOutputStream,
        screenInfo: OnboardingScreenInfoEvent,
    ) {
        val token = protoOutputStream.start(FIELD_INFO_LIST)
        protoOutputStream.write(FIELD_ONBOARDING_SCREEN, screenInfo.screen)
        for (action in screenInfo.actions) {
            protoOutputStream.write(FIELD_ONBOARDING_ACTIONS, action)
        }
        protoOutputStream.write(FIELD_DWELL_TIME_MILLIS, screenInfo.duration)
        protoOutputStream.end(token)
    }

    private companion object {
        // RepeatedOnboardingScreenInfo.info_list
        const val FIELD_INFO_LIST =
            ProtoStream.FIELD_COUNT_REPEATED or ProtoStream.FIELD_TYPE_MESSAGE or 1L
        // OnboardingScreenInfo.onboarding_screen
        const val FIELD_ONBOARDING_SCREEN =
            ProtoStream.FIELD_COUNT_SINGLE or ProtoStream.FIELD_TYPE_ENUM or 1L
        // OnboardingScreenInfo.onboarding_actions
        const val FIELD_ONBOARDING_ACTIONS =
            ProtoStream.FIELD_COUNT_REPEATED or ProtoStream.FIELD_TYPE_ENUM or 2L
        // OnboardingScreenInfo.dwell_time_millis
        const val FIELD_DWELL_TIME_MILLIS =
            ProtoStream.FIELD_COUNT_SINGLE or ProtoStream.FIELD_TYPE_INT64 or 3L
    }
}
