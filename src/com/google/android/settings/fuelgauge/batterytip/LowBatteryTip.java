/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;

import androidx.preference.Preference;

import com.android.settings.core.SubSettingLauncher;
import com.android.settings.fuelgauge.batterysaver.BatterySaverSettings;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.widget.BannerMessagePreference;

import com.google.android.settings.R;

/** Low battery tip with a dismiss button that opens Battery Saver when tapped. */
public class LowBatteryTip extends BatteryTip {
    private boolean mPowerSaveModeOn;

    public LowBatteryTip(@StateType int state, boolean powerSaveModeOn) {
        super(TipType.LOW_BATTERY, state, false /* showDialog */);
        mPowerSaveModeOn = powerSaveModeOn;
    }

    public LowBatteryTip(Parcel in) {
        super(in);
        mPowerSaveModeOn = in.readBoolean();
    }

    @Override
    public CharSequence getTitle(Context context) {
        return context.getString(com.android.settings.R.string.battery_tip_low_battery_title);
    }

    @Override
    public CharSequence getSummary(Context context) {
        return context.getString(com.android.settings.R.string.battery_tip_low_battery_summary);
    }

    @Override
    public int getIconId() {
        // Stores the icon in mState, as AOSP's LowBatteryTip does.
        return mState = R.drawable.ic_battery_low_battery_tip_saver;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        super.writeToParcel(dest, flags);
        dest.writeBoolean(mPowerSaveModeOn);
    }

    // Required by the AOSP base class. Stock has no callers, so R8 stripped it; follow the
    // AOSP tips that copy the state.
    @Override
    public void updateState(BatteryTip tip) {
        mState = tip.getState();
    }

    @Override
    public void log(Context context, MetricsFeatureProvider metricsFeatureProvider) {
        metricsFeatureProvider.action(context, SettingsEnums.ACTION_LOW_BATTERY_TIP, mState);
    }

    @Override
    public void updatePreference(Preference preference) {
        super.updatePreference(preference);
        final BannerMessagePreference bannerPreference =
                castToBannerMassagePreferenceSafely(preference);
        if (bannerPreference == null) {
            return;
        }
        bannerPreference.setDismissButtonOnClickListener(
                view -> bannerPreference.setVisible(false));
        bannerPreference.setDismissButtonVisible(true);
        bannerPreference.setSelectable(true);
        bannerPreference.setOnPreferenceClickListener(pref -> {
            FeatureFactory.getFeatureFactory()
                    .getMetricsFeatureProvider()
                    .action(
                            bannerPreference.getContext(),
                            SettingsEnums.ACTION_TIP_OPEN_BATTERY_SAVER_PAGE,
                            getType());
            new SubSettingLauncher(bannerPreference.getContext())
                    .setDestination(BatterySaverSettings.class.getName())
                    .setSourceMetricsCategory(getType())
                    .launch();
            return true;
        });
    }

    public void setState(int state) {
        mState = state;
    }

    @Override
    public int getState() {
        return mState;
    }

    public static final Parcelable.Creator CREATOR =
            new Parcelable.Creator() {
                public BatteryTip createFromParcel(Parcel in) {
                    return new LowBatteryTip(in);
                }

                public BatteryTip[] newArray(int size) {
                    return new LowBatteryTip[size];
                }
            };
}
