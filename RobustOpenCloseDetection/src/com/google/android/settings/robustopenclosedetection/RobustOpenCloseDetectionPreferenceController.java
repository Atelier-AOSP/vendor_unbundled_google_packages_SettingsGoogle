/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.robustopenclosedetection;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

/** Toggles detecting the fold open and close events from the hinge angle. */
public class RobustOpenCloseDetectionPreferenceController extends TogglePreferenceController {
    private static final String HINGE_ANGLE_LIDEVENT_ENABLED = "hinge_angle_lidevent_enabled";
    public static final int OFF = 0;
    public static final int ON = 1;

    private final MetricsFeatureProvider mMetricsFeatureProvider;

    public RobustOpenCloseDetectionPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }

    @Override
    public int getAvailabilityStatus() {
        return isRobustOpenCloseDetectionSupported() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(
                        mContext.getContentResolver(), HINGE_ANGLE_LIDEVENT_ENABLED, OFF)
                == ON;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        mMetricsFeatureProvider.action(
                mContext, SettingsEnums.ACTION_ROBUST_OPEN_CLOSE_DETECTION_CHANGED, isChecked);
        Settings.Secure.putInt(
                mContext.getContentResolver(), HINGE_ANGLE_LIDEVENT_ENABLED, isChecked ? ON : OFF);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return com.android.settings.R.string.menu_key_display;
    }

    private boolean isRobustOpenCloseDetectionSupported() {
        return mContext.getResources()
                .getBoolean(R.bool.config_robust_open_close_detection_setting_enabled);
    }
}
