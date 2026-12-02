/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

import com.google.android.settings.R;

public class AdaptiveTouchSensitivityPreferenceController extends TogglePreferenceController {
    public static final String ADAPTIVE_TOUCH_SENSITIVITY_ENABLED =
            "adaptive_touch_sensitivity_enabled";
    private static final String TAG = "AdaptiveTouchSensitivity";

    private MetricsFeatureProvider mMetricsFeatureProvider;

    public AdaptiveTouchSensitivityPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }

    @Override
    public int getAvailabilityStatus() {
        return mContext.getResources().getBoolean(R.bool.config_adaptive_touch_sensitivity_enabled)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return isAdaptiveTouchSensitivityEnabled();
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return updateAdaptiveTouchSensitivitySetting(isChecked);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return com.android.settings.R.string.menu_key_display;
    }

    private boolean isAdaptiveTouchSensitivityEnabled() {
        return Settings.Secure.getInt(
                        mContext.getContentResolver(), ADAPTIVE_TOUCH_SENSITIVITY_ENABLED, 1)
                == 1;
    }

    private boolean updateAdaptiveTouchSensitivitySetting(boolean enabled) {
        final boolean success =
                Settings.Secure.putInt(
                        mContext.getContentResolver(),
                        ADAPTIVE_TOUCH_SENSITIVITY_ENABLED,
                        enabled ? 1 : 0);
        if (!success) {
            Log.w(TAG, "Update settings database error!");
        }
        mMetricsFeatureProvider.action(
                mContext, SettingsEnums.ACTION_ADAPTIVE_TOUCH_SENSITIVITY_CHANGED, enabled);
        return success;
    }
}
