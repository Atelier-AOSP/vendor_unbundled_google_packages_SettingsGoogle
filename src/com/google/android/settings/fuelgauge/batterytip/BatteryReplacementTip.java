/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.Html;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;
import com.android.settingslib.HelpUtils;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.widget.BannerMessagePreference;

import com.google.android.settings.R;

/** Tip recommending a battery replacement. */
public class BatteryReplacementTip extends BatteryTip {
    private static final String TAG = "BatteryReplacementTip";

    // Not restored from a Parcel, as stock.
    private int mBatteryHealth;

    public BatteryReplacementTip(@StateType int state, int batteryHealth) {
        super(TipType.BATTERY_HEALTH, state, false /* showDialog */);
        mBatteryHealth = batteryHealth;
    }

    BatteryReplacementTip(Parcel in) {
        super(in);
    }

    @Override
    public CharSequence getTitle(Context context) {
        return context.getString(R.string.battery_tip_replacement_title);
    }

    @Override
    public CharSequence getSummary(Context context) {
        int summary =
                mBatteryHealth == BatteryManager.BATTERY_HEALTH_DEAD
                        ? R.string.battery_tip_replacement_summary
                        : R.string.battery_tip_early_replacement_summary;
        return Html.fromHtml(context.getString(summary), Html.FROM_HTML_MODE_LEGACY);
    }

    @Override
    public int getIconId() {
        return com.android.settings.R.drawable.ic_battery_alert_24dp;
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
        final BannerMessagePreference bannerPreference =
                castToBannerMassagePreferenceSafely(preference);
        if (bannerPreference == null) {
            return;
        }
        final Context context = preference.getContext();
        bannerPreference.setSelectable(true);
        bannerPreference.setOnPreferenceClickListener(pref -> {
            Intent helpIntent =
                    HelpUtils.getHelpIntent(
                            context, context.getString(R.string.help_url_battery_replacement), "");
            if (helpIntent != null) {
                try {
                    context.startActivity(helpIntent);
                } catch (Exception e) {
                    Log.e(TAG, "can't start action: " + helpIntent, e);
                }
            }
            return true;
        });
    }

    public static final Parcelable.Creator CREATOR =
            new Parcelable.Creator() {
                public BatteryTip createFromParcel(Parcel in) {
                    return new BatteryReplacementTip(in);
                }

                public BatteryTip[] newArray(int size) {
                    return new BatteryReplacementTip[size];
                }
            };
}
