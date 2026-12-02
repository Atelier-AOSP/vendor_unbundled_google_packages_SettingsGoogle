/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.future.biometrics.faceenroll.metrics;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

/** Represents the OnboardingScreenInfo proto message. */
public class OnboardingScreenInfoEvent implements Parcelable {
    private final int mScreen;
    private final long mDuration;
    private final int[] mActions;

    public OnboardingScreenInfoEvent(int screen, long duration, int[] actions) {
        mScreen = screen;
        mDuration = duration;
        mActions = actions;
    }

    protected OnboardingScreenInfoEvent(Parcel in) {
        mScreen = in.readInt();
        mDuration = in.readLong();
        mActions = in.createIntArray();
    }

    public static final Creator<OnboardingScreenInfoEvent> CREATOR =
            new Creator<>() {
                @Override
                public OnboardingScreenInfoEvent createFromParcel(Parcel in) {
                    return new OnboardingScreenInfoEvent(in);
                }

                @Override
                public OnboardingScreenInfoEvent[] newArray(int size) {
                    return new OnboardingScreenInfoEvent[size];
                }
            };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(mScreen);
        dest.writeLong(mDuration);
        dest.writeIntArray(mActions);
    }

    public int getScreen() {
        return mScreen;
    }

    public long getDuration() {
        return mDuration;
    }

    public int[] getActions() {
        return mActions;
    }

    @Override
    public String toString() {
        return "OnboardingScreenInfoEvent{"
                + "screen="
                + mScreen
                + ", duration="
                + mDuration
                + ", action="
                + Arrays.toString(mActions)
                + "}";
    }
}
