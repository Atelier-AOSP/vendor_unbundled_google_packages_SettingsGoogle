/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification.syncacrossdevices;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.Objects;

/** A feature that syncs across the user's devices, shown in the notification settings. */
public class SyncAcrossDevicesFeature implements Parcelable {
    private final String mTitle;
    private final String mSummary;
    private final Bitmap mIcon;
    private final ComponentName mComponentName;

    private SyncAcrossDevicesFeature(Builder builder) {
        mTitle = builder.mTitle;
        mSummary = builder.mSummary;
        mIcon = builder.mIcon;
        mComponentName = builder.mComponentName;
    }

    protected SyncAcrossDevicesFeature(Parcel in) {
        mTitle = in.readString();
        mSummary = in.readString();
        if (in.readInt() > 0) {
            mIcon = Bitmap.CREATOR.createFromParcel(in);
        } else {
            mIcon = null;
        }
        mComponentName = ComponentName.readFromParcel(in);
    }

    public String getTitle() {
        return mTitle;
    }

    public String getSummary() {
        return mSummary;
    }

    public Bitmap getIcon() {
        return mIcon;
    }

    public ComponentName getComponentName() {
        return mComponentName;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mTitle);
        dest.writeString(mSummary);
        if (mIcon != null) {
            dest.writeInt(1);
            mIcon.writeToParcel(dest, 0);
        } else {
            dest.writeInt(0);
        }
        ComponentName.writeToParcel(mComponentName, dest);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof SyncAcrossDevicesFeature)) {
            return false;
        }
        SyncAcrossDevicesFeature other = (SyncAcrossDevicesFeature) obj;
        if (!Objects.equals(mTitle, other.getTitle())
                || !Objects.equals(mSummary, other.getSummary())
                || !Objects.equals(mComponentName, other.getComponentName())) {
            return false;
        }
        if (mIcon == null) {
            return other.getIcon() == null;
        }
        return other.getIcon() != null && mIcon.sameAs(other.getIcon());
    }

    @Override
    public int hashCode() {
        return Objects.hash(mTitle, mSummary, mComponentName, mIcon);
    }

    @Override
    public String toString() {
        return "Feature: title="
                + mTitle
                + ", summary="
                + mSummary
                + ", componentName="
                + mComponentName;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final Parcelable.Creator<SyncAcrossDevicesFeature> CREATOR =
            new Parcelable.Creator<>() {
                @Override
                public SyncAcrossDevicesFeature createFromParcel(Parcel in) {
                    return new SyncAcrossDevicesFeature(in);
                }

                @Override
                public SyncAcrossDevicesFeature[] newArray(int size) {
                    return new SyncAcrossDevicesFeature[size];
                }
            };

    /** Builder for {@link SyncAcrossDevicesFeature}. */
    public static final class Builder {
        private String mTitle;
        private String mSummary;
        private Bitmap mIcon;
        private ComponentName mComponentName;

        public Builder setTitle(String title) {
            mTitle = title;
            return this;
        }

        public Builder setSummary(String summary) {
            mSummary = summary;
            return this;
        }

        public Builder setIcon(Bitmap icon) {
            mIcon = icon;
            return this;
        }

        public Builder setComponentName(ComponentName componentName) {
            mComponentName = componentName;
            return this;
        }

        public SyncAcrossDevicesFeature build() {
            return new SyncAcrossDevicesFeature(this);
        }
    }
}
