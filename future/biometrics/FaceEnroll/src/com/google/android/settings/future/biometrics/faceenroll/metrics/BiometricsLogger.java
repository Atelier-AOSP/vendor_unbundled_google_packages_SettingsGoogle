/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll.metrics;

import android.os.Build;
import android.util.Log;

import androidx.annotation.Nullable;

import com.android.settings.biometrics.BiometricsOnboardingProto.FromSource;
import com.android.settings.biometrics.BiometricsOnboardingProto.Modality;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingAction;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingResult;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingScreen;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingScreenInfo;
import com.android.settings.biometrics.BiometricsOnboardingProto.RepeatedOnboardingScreenInfo;
import com.android.settings.biometrics.BiometricsOnboardingProto.SettingsBiometricsOnboarding;

import com.google.protobuf.InvalidProtocolBufferException;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts {@link OnboardingEvent} to and from the SettingsBiometricsOnboarding proto, which the
 * enroll flow passes between activities as bytes.
 */
// Stock is abstract only because R8 found no instantiation.
public class BiometricsLogger {
    public static final String TAG = "BiometricsLogger";
    public static final Boolean LOGGABLE = Build.isDebuggable();

    /** The bundle extra key for the onboarding event in bytes. */
    public static String EXTRA_BIOMETRICS_ONBOARDING_EVENT_BYTES =
            "biometrics_onboarding_event_bytes";

    /** Converts the event to a proto message byte array. */
    public static byte[] eventToMessageByteArray(OnboardingEvent event) {
        return eventToMessage(event).toByteArray();
    }

    /** Converts a proto message byte array to an event. */
    @Nullable
    public static OnboardingEvent messageByteArrayToEvent(byte[] message) {
        if (message != null && message.length != 0) {
            try {
                return new OnboardingEvent(
                        SettingsBiometricsOnboarding.newBuilder().mergeFrom(message).build());
            } catch (InvalidProtocolBufferException e) {
                Log.w(TAG, e.getMessage());
            }
        }
        return null;
    }

    private static SettingsBiometricsOnboarding eventToMessage(OnboardingEvent event) {
        final List<OnboardingScreenInfo> infoList = new ArrayList<>();
        for (OnboardingScreenInfoEvent screenInfo : event.getScreenInfos()) {
            final List<OnboardingAction> actions = new ArrayList<>();
            for (int action : screenInfo.getActions()) {
                actions.add(OnboardingAction.forNumber(action));
            }
            infoList.add(
                    OnboardingScreenInfo.newBuilder()
                            .setOnboardingScreen(OnboardingScreen.forNumber(screenInfo.getScreen()))
                            .setDwellTimeMillis(screenInfo.getDuration())
                            .addAllOnboardingActions(actions)
                            .build());
        }
        return SettingsBiometricsOnboarding.newBuilder()
                .setModality(Modality.forNumber(event.getModality()))
                .setFromSource(FromSource.forNumber(event.getFromSource()))
                .setUser(event.getUserId())
                .setEnrolledCount(event.getEnrolledCount())
                .setDurationMillis(event.getDuration())
                .setCapybaraStatus(event.getCapybaraStatus())
                .setResultCode(OnboardingResult.forNumber(event.getResultCode()))
                .setErrorCode(event.getErrorCode())
                .setOnboardingScreenInfoList(
                        RepeatedOnboardingScreenInfo.newBuilder().addAllInfoList(infoList).build())
                .build();
    }
}
