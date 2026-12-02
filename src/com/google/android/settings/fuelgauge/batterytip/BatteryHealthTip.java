/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.BatteryManager;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.preference.Preference;

import com.android.settings.Utils;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;
import com.android.settingslib.HelpUtils;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.widget.BannerMessagePreference;

import com.google.android.settings.R;

/** Tip shown when the battery health is reduced or can't be detected. */
public class BatteryHealthTip extends BatteryTip {
    private static final String TAG = "BatteryHealthTip";

    // Not restored from a Parcel, as stock.
    private int mHealthStatus;

    public BatteryHealthTip(Parcel in) {
        super(in);
    }

    public BatteryHealthTip(@StateType int state, int healthStatus) {
        super(TipType.BATTERY_WARNING, state, false /* showDialog */);
        mHealthStatus = healthStatus;
    }

    @Override
    public CharSequence getTitle(Context context) {
        switch (mHealthStatus) {
            case BatteryManager.BATTERY_HEALTH_DEAD:
                return context.getString(R.string.battery_tip_battery_health_reduced_title);
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                return context.getString(R.string.battery_tip_battery_health_unknown_title);
            default:
                return null;
        }
    }

    @Override
    public CharSequence getSummary(Context context) {
        return null;
    }

    @Override
    public int getIconId() {
        switch (mHealthStatus) {
            case BatteryManager.BATTERY_HEALTH_DEAD:
                return R.drawable.ic_battery_health_reduced;
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                return R.drawable.ic_battery_health_unknown;
            default:
                return 0;
        }
    }

    // Required by the AOSP base class. Stock has no callers, so R8 stripped it; follow the
    // AOSP tips that copy the state.
    @Override
    public void updateState(BatteryTip tip) {
        mState = tip.getState();
    }

    @Override
    public void log(Context context, MetricsFeatureProvider metricsFeatureProvider) {
        metricsFeatureProvider.action(context, SettingsEnums.ACTION_BATTERY_HEALTH_TIP, mState);
    }

    @Override
    public void updatePreference(Preference preference) {
        super.updatePreference(preference);
        final Context context = preference.getContext();
        final BannerMessagePreference bannerPreference =
                castToBannerMassagePreferenceSafely(preference);
        if (bannerPreference == null) {
            Log.e(TAG, "cast Preference to CardPreference failed");
            return;
        }
        bannerPreference.setSelectable(false);
        bannerPreference.setNegativeButtonText(
                Utils.createAccessibleSequence(
                        context.getString(com.android.settings.R.string.learn_more),
                        context.getString(
                                R.string.battery_tip_battery_health_learn_more_description)));
        bannerPreference.setNegativeButtonOnClickListener(view ->
                ActivityCompat.startActivityForResult(
                        (Activity) preference.getContext(),
                        HelpUtils.getHelpIntent(context, context.getString(getHelpUrl()), ""),
                        0 /* requestCode */,
                        null /* options */));
        bannerPreference.setNegativeButtonVisible(true);
    }

    private int getHelpUrl() {
        switch (mHealthStatus) {
            case BatteryManager.BATTERY_HEALTH_DEAD:
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                return R.string.help_url_battery_health_states;
            default:
                return 0;
        }
    }

    public static final Parcelable.Creator CREATOR =
            new Parcelable.Creator() {
                public BatteryTip createFromParcel(Parcel in) {
                    return new BatteryHealthTip(in);
                }

                public BatteryTip[] newArray(int size) {
                    return new BatteryHealthTip[size];
                }
            };
}
