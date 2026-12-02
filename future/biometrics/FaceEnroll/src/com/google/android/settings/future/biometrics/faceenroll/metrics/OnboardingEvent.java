/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll.metrics;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingAction;
import com.android.settings.biometrics.BiometricsOnboardingProto.OnboardingScreenInfo;
import com.android.settings.biometrics.BiometricsOnboardingProto.SettingsBiometricsOnboarding;

import java.util.ArrayList;
import java.util.List;

/** Represents the SettingsBiometricsOnboarding proto message. */
public class OnboardingEvent implements Parcelable {
    private int mModality;
    private int mFromSource;
    private int mUserId;
    private int mEnrolledCount;
    private long mDuration;
    private int mCapybaraStatus;
    private int mResultCode;
    private int mErrorCode;
    private List<OnboardingScreenInfoEvent> mScreenInfos = new ArrayList<>();

    public OnboardingEvent(SettingsBiometricsOnboarding message) {
        mModality = message.getModality().getNumber();
        mFromSource = message.getFromSource().getNumber();
        mUserId = message.getUser();
        mEnrolledCount = message.getEnrolledCount();
        mDuration = message.getDurationMillis();
        mCapybaraStatus = message.getCapybaraStatus();
        mResultCode = message.getResultCode().getNumber();
        mErrorCode = message.getErrorCode();
        for (OnboardingScreenInfo info : message.getOnboardingScreenInfoList().getInfoListList()) {
            mScreenInfos.add(
                    new OnboardingScreenInfoEvent(
                            info.getOnboardingScreen().getNumber(),
                            info.getDwellTimeMillis(),
                            info.getOnboardingActionsList().stream()
                                    .mapToInt(OnboardingAction::getNumber)
                                    .toArray()));
        }
    }

    protected OnboardingEvent(Parcel in) {
        mModality = in.readInt();
        mFromSource = in.readInt();
        mUserId = in.readInt();
        mEnrolledCount = in.readInt();
        mDuration = in.readLong();
        mCapybaraStatus = in.readInt();
        mResultCode = in.readInt();
        mErrorCode = in.readInt();
        in.readTypedList(mScreenInfos, OnboardingScreenInfoEvent.CREATOR);
    }

    public int getModality() {
        return mModality;
    }

    public int getFromSource() {
        return mFromSource;
    }

    public int getUserId() {
        return mUserId;
    }

    public int getEnrolledCount() {
        return mEnrolledCount;
    }

    public long getDuration() {
        return mDuration;
    }

    public int getCapybaraStatus() {
        return mCapybaraStatus;
    }

    public int getResultCode() {
        return mResultCode;
    }

    public int getErrorCode() {
        return mErrorCode;
    }

    public void setErrorCode(int errorCode) {
        mErrorCode = errorCode;
    }

    @NonNull
    public List<OnboardingScreenInfoEvent> getScreenInfos() {
        return mScreenInfos;
    }

    /** Adds screen info. */
    public void addScreenInfo(@NonNull OnboardingScreenInfoEvent screenInfo) {
        mScreenInfos.add(screenInfo);
    }

    public static final Creator<OnboardingEvent> CREATOR =
            new Creator<>() {
                @Override
                public OnboardingEvent createFromParcel(Parcel in) {
                    return new OnboardingEvent(in);
                }

                @Override
                public OnboardingEvent[] newArray(int size) {
                    return new OnboardingEvent[size];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(mModality);
        dest.writeInt(mFromSource);
        dest.writeInt(mUserId);
        dest.writeInt(mEnrolledCount);
        dest.writeLong(mDuration);
        dest.writeInt(mCapybaraStatus);
        dest.writeInt(mResultCode);
        dest.writeInt(mErrorCode);
        dest.writeTypedList(mScreenInfos);
    }

    @Override
    public String toString() {
        return "BiometricsOnboardingEvent{"
                + "mModality="
                + mModality
                + ", mSource="
                + mFromSource
                + ", mUserId="
                + mUserId
                + ", mEnrolledCount="
                + mEnrolledCount
                + ", mTotalTime="
                + mDuration
                + ", mCapybaraStatus="
                + mCapybaraStatus
                + ", mResultCode="
                + mResultCode
                + ", mErrorCode="
                + mErrorCode
                + ", mScreenInfos="
                + screenInfosToString()
                + "}";
    }

    private String screenInfosToString() {
        final StringBuilder sb = new StringBuilder("{");
        for (OnboardingScreenInfoEvent screenInfo : mScreenInfos) {
            sb.append(screenInfo.toString());
            sb.append(", ");
        }
        sb.append("}");
        return sb.toString();
    }
}
