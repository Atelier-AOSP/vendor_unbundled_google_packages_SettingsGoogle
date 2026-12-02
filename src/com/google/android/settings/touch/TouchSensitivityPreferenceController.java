/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.SystemProperties;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

import com.google.android.settings.R;

/** Toggles increased touch sensitivity, for use with screen protectors. */
public class TouchSensitivityPreferenceController extends TogglePreferenceController {
    public static final String TOUCH_SENSITIVITY_ENABLED = "touch_sensitivity_enabled";
    public static final String TOUCH_SENSITIVITY_PROP = "debug.touch_sensitivity_mode";
    public static final int OFF = 0;
    public static final int ON = 1;

    private MetricsFeatureProvider mMetricsFeatureProvider;

    public TouchSensitivityPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final Preference preference = screen.findPreference(getPreferenceKey());
        if (mContext.getResources().getBoolean(R.bool.config_screen_protector_notification_v2)) {
            preference.setTitle(R.string.touch_sensitivity_title_v2);
            preference.setSummary(R.string.touch_sensitivity_summary_v2);
        } else {
            preference.setTitle(R.string.touch_sensitivity_title);
            preference.setSummary(R.string.touch_sensitivity_summary);
        }
    }

    @Override
    public int getAvailabilityStatus() {
        return mContext.getResources().getBoolean(R.bool.config_show_touch_sensitivity)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), TOUCH_SENSITIVITY_ENABLED, OFF)
                == ON;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        Settings.Secure.putInt(
                mContext.getContentResolver(), TOUCH_SENSITIVITY_ENABLED, isChecked ? ON : OFF);
        SystemProperties.set(TOUCH_SENSITIVITY_PROP, isChecked ? "1" : "0");
        mMetricsFeatureProvider.action(
                mContext, SettingsEnums.ACTION_TOUCH_SENSITIVITY_CHANGED, isChecked);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return com.android.settings.R.string.menu_key_display;
    }
}
