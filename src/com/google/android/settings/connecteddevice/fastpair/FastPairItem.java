/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.connecteddevice.fastpair;

import android.graphics.Bitmap;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;
import java.util.Objects;

/** An unpaired Fast Pair device previously used with the user's account. */
public class FastPairItem implements Parcelable {
    public static final Parcelable.Creator<FastPairItem> CREATOR =
            new Parcelable.Creator<FastPairItem>() {
                @Override
                public FastPairItem createFromParcel(Parcel in) {
                    return new FastPairItem(in);
                }

                @Override
                public FastPairItem[] newArray(int size) {
                    return new FastPairItem[size];
                }
            };

    private final String mTitle;
    private final Bitmap mIcon;
    private final long mLastObservationTimestampMillis;
    private final byte[] mAccountKey;
    private final int mDeviceType;

    private FastPairItem(Builder builder) {
        mTitle = builder.mTitle;
        mIcon = builder.mIcon;
        mLastObservationTimestampMillis = builder.mLastObservationTimestampMillis;
        mAccountKey = builder.mAccountKey;
        mDeviceType = builder.mDeviceType;
    }

    protected FastPairItem(Parcel in) {
        mTitle = in.readStringNoHelper();
        mIcon = in.readParcelable(Bitmap.class.getClassLoader());
        mLastObservationTimestampMillis = in.readLong();
        mAccountKey = in.readBlob();
        mDeviceType = in.readInt();
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getTitle() {
        return mTitle;
    }

    public Bitmap getIcon() {
        return mIcon;
    }

    public long getLastObservationTimestampMillis() {
        return mLastObservationTimestampMillis;
    }

    public byte[] getAccountKey() {
        return mAccountKey;
    }

    public int getDeviceType() {
        return mDeviceType;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeStringNoHelper(mTitle);
        dest.writeParcelable(mIcon, flags);
        dest.writeLong(mLastObservationTimestampMillis);
        dest.writeByteArray(mAccountKey);
        dest.writeInt(mDeviceType);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof FastPairItem)) {
            return false;
        }
        final FastPairItem other = (FastPairItem) obj;
        final boolean sameIcon =
                mIcon == null
                        ? other.getIcon() == null
                        : other.getIcon() != null && mIcon.sameAs(other.getIcon());
        return Objects.equals(mTitle, other.getTitle())
                && sameIcon
                && mLastObservationTimestampMillis == other.getLastObservationTimestampMillis()
                && Arrays.equals(mAccountKey, other.getAccountKey())
                && mDeviceType == other.getDeviceType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                mTitle, mLastObservationTimestampMillis, Arrays.hashCode(mAccountKey), mDeviceType);
    }

    /** Builder for {@link FastPairItem}. */
    public static final class Builder {
        private String mTitle;
        private Bitmap mIcon;
        private long mLastObservationTimestampMillis;
        private byte[] mAccountKey;
        private int mDeviceType;

        public Builder setTitle(String title) {
            mTitle = title;
            return this;
        }

        public Builder setIcon(Bitmap icon) {
            mIcon = icon;
            return this;
        }

        public Builder setLastObservationTimestampMillis(long timestampMillis) {
            mLastObservationTimestampMillis = timestampMillis;
            return this;
        }

        public Builder setAccountKey(byte[] accountKey) {
            mAccountKey = accountKey;
            return this;
        }

        public Builder setDeviceType(int deviceType) {
            mDeviceType = deviceType;
            return this;
        }

        public FastPairItem build() {
            return new FastPairItem(this);
        }
    }
}
