/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network.telephony;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.telephony.TelephonyManager;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.network.telephony.AbstractSubscriptionPreferenceController;
import com.android.settingslib.utils.ThreadUtils;

import com.google.android.settings.R;

import java.util.concurrent.Executors;

/** Preference controller for Xfinity Mobile WifiPowerBoost settings. */
public class XfinitySpeedBoostPreferenceController
        extends AbstractSubscriptionPreferenceController {
    private static final String TAG = "XfinitySpeedBoostPreferenceController";
    private static final int XFINITY_CARRIER_ID = 2032;
    private static final String SPEED_BOOST_PACKAGE = "com.google.android.apps.scone";
    private static final String XFINITY_INJECTED_SETTINGS_ACTIVITY =
            "com.google.android.apps.scone.speedboost.settings.InjectedXfinitySettingsActivity";
    private static final Uri XFINITY_SPEED_BOOST_ENABLED_CONTENT_PROVIDER_URI =
            Uri.parse(
                    "content://com.google.android.apps.scone.speedboost.settings.PreferencesProvider/xfinitySpeedBoostEnabled");

    public XfinitySpeedBoostPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return false;
        }
        Intent intent = getSettingsActivityIntent();
        if (intent != null) {
            mContext.startActivity(intent);
        }
        return true;
    }

    @Override
    public int getAvailabilityStatus(int subId) {
        return isXfinitySim() && getSettingsActivityIntent() != null
                ? AVAILABLE
                : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference preference = screen.findPreference(getPreferenceKey());
        Executors.newFixedThreadPool(1)
                .execute(() -> {
                    boolean enabled = getSpeedBoostEnabledState();
                    ThreadUtils.postOnMainThread(() -> updateSummary(preference, enabled));
                });
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference != null) {
            preference.setEnabled(!mIsAirplaneModeOn);
        }
    }

    private boolean isXfinitySim() {
        return mContext.getSystemService(TelephonyManager.class)
                        .createForSubscriptionId(mSubId)
                        .getSimCarrierId()
                == XFINITY_CARRIER_ID;
    }

    private Intent getSettingsActivityIntent() {
        ComponentName componentName =
                new ComponentName(SPEED_BOOST_PACKAGE, XFINITY_INJECTED_SETTINGS_ACTIVITY);
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.setComponent(componentName);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        if (mContext.getPackageManager().resolveActivity(intent, 0) != null) {
            return intent;
        }
        return null;
    }

    private void updateSummary(Preference preference, boolean enabled) {
        String summary =
                enabled
                        ? mContext.getString(R.string.speed_boost_summary_on)
                        : mContext.getString(R.string.speed_boost_summary_off);
        preference.setSummary(summary);
    }

    private boolean getSpeedBoostEnabledState() {
        try (Cursor cursor =
                mContext.getContentResolver()
                        .query(
                                XFINITY_SPEED_BOOST_ENABLED_CONTENT_PROVIDER_URI,
                                null,
                                null,
                                null,
                                null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(cursor.getColumnIndex("value")).equals("true");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to get Xfinity Speed Boost enabled state", e);
        }
        return false;
    }
}
