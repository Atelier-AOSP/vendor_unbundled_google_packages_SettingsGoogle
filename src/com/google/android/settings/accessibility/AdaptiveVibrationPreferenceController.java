/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

import com.google.android.settings.R;

public class AdaptiveVibrationPreferenceController extends BasePreferenceController
        implements LifecycleObserver, OnStart, OnStop {
    private static final String ADAPTIVE_HAPTICS_SETTING_KEY = "adaptive_haptics_v2_enable";
    private static final String MAIN_VIBRATION_SWITCH_KEY = Settings.System.VIBRATE_ON;
    private static final Uri MAIN_VIBRATION_SWITCH_URI =
            Settings.System.getUriFor(MAIN_VIBRATION_SWITCH_KEY);

    private final boolean mFeatureEnabled;
    private final ContentObserver mMainVibrationSwitchObserver;
    private Preference mPreference;

    public AdaptiveVibrationPreferenceController(Context context, String preferenceKey) {
        this(
                context,
                preferenceKey,
                context.getResources().getBoolean(R.bool.config_adaptive_alert_vibration_enabled));
    }

    public AdaptiveVibrationPreferenceController(
            Context context, String preferenceKey, boolean featureEnabled) {
        super(context, preferenceKey);
        mFeatureEnabled = featureEnabled;
        mMainVibrationSwitchObserver =
                new ContentObserver(Looper.myLooper() != null ? new Handler(true) : null) {
                    @Override
                    public void onChange(boolean selfChange, Uri uri) {
                        updateState(mPreference);
                    }
                };
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference != null) {
            mPreference.setEnabled(isEnabled());
        }
    }

    @Override
    public int getAvailabilityStatus() {
        return mFeatureEnabled ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public CharSequence getSummary() {
        return mContext.getString(
                isEnabled() && getAdaptiveHapticsSetting()
                        ? R.string.adaptive_vibration_summary_on
                        : R.string.adaptive_vibration_summary_off);
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference != null) {
            preference.setEnabled(isEnabled());
        }
    }

    @Override
    public void onStart() {
        mContext.getContentResolver()
                .registerContentObserver(
                        MAIN_VIBRATION_SWITCH_URI, false, mMainVibrationSwitchObserver);
    }

    @Override
    public void onStop() {
        mContext.getContentResolver().unregisterContentObserver(mMainVibrationSwitchObserver);
    }

    private boolean isEnabled() {
        return mFeatureEnabled
                && Settings.System.getInt(
                                mContext.getContentResolver(), MAIN_VIBRATION_SWITCH_KEY, 1)
                        == 1;
    }

    private boolean getAdaptiveHapticsSetting() {
        return Settings.Secure.getInt(
                        mContext.getContentResolver(), ADAPTIVE_HAPTICS_SETTING_KEY, 0)
                == 1;
    }
}
