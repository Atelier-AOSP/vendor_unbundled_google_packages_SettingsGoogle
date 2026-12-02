/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.os.VibrationAttributes;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.accessibility.VibrationPreferenceConfig;
import com.android.settings.core.TogglePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

public class AdaptiveHapticsTogglePreferenceController extends TogglePreferenceController
        implements LifecycleObserver, OnStart, OnStop {
    protected static final String TAG = "AdaptiveHapticsTogglePreferenceController";

    private static final String ADAPTIVE_HAPTICS_SETTING_KEY = "adaptive_haptics_enable";
    private static final String ADAPTIVE_HAPTICS_SYSTEM_PROPERTY =
            "vibrator.adaptive_haptics.enabled";
    private static final String MAIN_VIBRATION_SWITCH_KEY = Settings.System.VIBRATE_ON;
    private static final Uri MAIN_VIBRATION_SWITCH_URI =
            Settings.System.getUriFor(MAIN_VIBRATION_SWITCH_KEY);

    private final boolean mFeatureEnabled;
    private final ContentObserver mMainVibrationSwitchObserver;
    private final Vibrator mVibrator;
    private Preference mPreference;

    public AdaptiveHapticsTogglePreferenceController(Context context, String preferenceKey) {
        // ??? Stock reads config_adaptive_alert_vibration_enabled here but always passes false:
        // this toggle is superseded by Adaptive vibration. `&& false` stands in for the
        // condition R8 folded away.
        this(
                context,
                preferenceKey,
                context.getResources()
                                .getBoolean(
                                        com.google.android.settings.R.bool
                                                .config_adaptive_alert_vibration_enabled)
                        && false);
    }

    public AdaptiveHapticsTogglePreferenceController(
            Context context, String preferenceKey, boolean featureEnabled) {
        super(context, preferenceKey);
        mFeatureEnabled = featureEnabled;
        mVibrator = context.getSystemService(Vibrator.class);
        mMainVibrationSwitchObserver =
                new ContentObserver(Looper.myLooper() != null ? new Handler(true) : null) {
                    @Override
                    public void onChange(boolean selfChange, Uri uri) {
                        updateState(mPreference);
                    }
                };
    }

    @Override
    public int getAvailabilityStatus() {
        return mFeatureEnabled ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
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

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        mPreference.setEnabled(isEnabled());
    }

    @Override
    public boolean isChecked() {
        return isEnabled() && getAdaptiveHapticsSetting();
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!mFeatureEnabled) {
            return false;
        }
        updateAdaptiveHapticsSetting(isChecked);
        updateAdaptiveHapticsSystemProperty(isChecked);
        if (isChecked) {
            VibrationPreferenceConfig.playVibrationPreview(
                    mVibrator, VibrationAttributes.USAGE_TOUCH);
        }
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_accessibility;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference != null) {
            preference.setEnabled(isEnabled());
            updateAdaptiveHapticsSystemProperty(isChecked());
        }
    }

    private boolean isEnabled() {
        return mFeatureEnabled
                && Settings.System.getInt(
                                mContext.getContentResolver(), MAIN_VIBRATION_SWITCH_KEY, 1)
                        == 1;
    }

    private void updateAdaptiveHapticsSetting(boolean enabled) {
        if (getAdaptiveHapticsSetting() != enabled) {
            Log.d(TAG, "updateAdaptiveHapticsSetting " + enabled);
            Settings.Secure.putInt(
                    mContext.getContentResolver(), ADAPTIVE_HAPTICS_SETTING_KEY, enabled ? 1 : 0);
        }
    }

    private void updateAdaptiveHapticsSystemProperty(boolean enabled) {
        if (getAdaptiveHapticsSystemProperty() != enabled) {
            Log.d(TAG, "updateAdaptiveHapticsSystemProperty " + enabled);
            SystemProperties.set(ADAPTIVE_HAPTICS_SYSTEM_PROPERTY, enabled ? "1" : "0");
        }
    }

    private boolean getAdaptiveHapticsSetting() {
        return Settings.Secure.getInt(
                        mContext.getContentResolver(), ADAPTIVE_HAPTICS_SETTING_KEY, 0)
                == 1;
    }

    private boolean getAdaptiveHapticsSystemProperty() {
        return SystemProperties.get(ADAPTIVE_HAPTICS_SYSTEM_PROPERTY).equals("1");
    }
}
