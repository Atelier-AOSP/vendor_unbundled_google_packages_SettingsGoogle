/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display;

import static android.provider.Settings.Secure.CONTEXTUAL_SCREEN_TIMEOUT_ENABLED;

import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.provider.Settings;

import androidx.annotation.VisibleForTesting;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.RestrictedSwitchPreference;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;

import com.google.android.settings.R;

public class ContextualTimeoutPreferenceController extends TogglePreferenceController {

    private static final int OFF = 0;
    private static final int ON = 1;

    public static final String PREFERENCE_KEY = "contextual_timeout";
    public static final int DEFAULT_VALUE = OFF;

    @VisibleForTesting
    static final String CONTEXTUAL_TIMEOUT_PREF = "contextual_timeout_shared_prefs";

    @VisibleForTesting static final String USER_APPLIED_SETTING_KEY = "USER_SETTING_APPLIED";

    private final MetricsFeatureProvider mMetricsFeatureProvider;

    @VisibleForTesting RestrictedSwitchPreference mPreference;

    public ContextualTimeoutPreferenceController(Context context, String key) {
        super(context, key);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }

    public void addToScreen(PreferenceScreen screen) {
        updatePreference();
        screen.addPreference(mPreference);
    }

    public void updatePreference() {
        initializePreference();
        mPreference.setChecked(isChecked());
        mPreference.setEnabled(isContextualTimeoutSupported());
    }

    @VisibleForTesting
    void initializePreference() {
        if (mPreference != null) {
            return;
        }
        mPreference = new RestrictedSwitchPreference(mContext);
        mPreference.setTitle(R.string.contextual_timeout_title);
        mPreference.setSummary(R.string.contextual_timeout_description);
        mPreference.setChecked(isChecked());
        mPreference.setKey(PREFERENCE_KEY);
        mPreference.setOnPreferenceClickListener(preference -> {
            boolean isChecked = ((RestrictedSwitchPreference) preference).isChecked();
            mMetricsFeatureProvider.action(
                    mContext, SettingsEnums.ACTION_ADAPTIVE_TIMEOUT_CHANGED, isChecked);
            Settings.Secure.putIntForUser(
                    mContext.getContentResolver(),
                    CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                    isChecked ? ON : OFF,
                    ActivityManager.getCurrentUser());
            userAppliedSetting(mContext);
            return true;
        });
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getIntForUser(
                        mContext.getContentResolver(),
                        CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                        DEFAULT_VALUE,
                        ActivityManager.getCurrentUser())
                == ON;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Secure.putIntForUser(
                mContext.getContentResolver(),
                CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                isChecked ? ON : OFF,
                ActivityManager.getCurrentUser());
    }

    @Override
    public int getAvailabilityStatus() {
        return isContextualTimeoutSupported() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return com.android.settings.R.string.menu_key_display;
    }

    public boolean isContextualTimeoutSupported() {
        if (!mContext.getResources()
                .getBoolean(R.bool.config_early_screen_timeout_detector_enabled)) {
            return false;
        }
        // ??? Stock then reads a Supplier<Boolean> that R8 folded to true, most likely the
        // read-only enable_early_screen_timeout_detector power flag.
        return true;
    }

    static void phenotypeEnable(Context context) {
        if (isSettingUserApplied(context)) {
            return;
        }
        Settings.Secure.putIntForUser(
                context.getContentResolver(),
                CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                ON,
                ActivityManager.getCurrentUser());
    }

    static void phenotypeRollback(Context context) {
        if (isSettingUserApplied(context) || isDefaultSetting(context)) {
            return;
        }
        Settings.Secure.putIntForUser(
                context.getContentResolver(),
                CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                OFF,
                ActivityManager.getCurrentUser());
    }

    private static boolean isDefaultSetting(Context context) {
        try {
            Settings.Secure.getIntForUser(
                    context.getContentResolver(),
                    CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                    ActivityManager.getCurrentUser());
            return false;
        } catch (Settings.SettingNotFoundException e) {
            return true;
        }
    }

    static void userAppliedSetting(Context context) {
        context.getSharedPreferences(CONTEXTUAL_TIMEOUT_PREF, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(USER_APPLIED_SETTING_KEY, true)
                .apply();
    }

    private static boolean isSettingUserApplied(Context context) {
        return context.getSharedPreferences(CONTEXTUAL_TIMEOUT_PREF, Context.MODE_PRIVATE)
                .getBoolean(USER_APPLIED_SETTING_KEY, false);
    }
}
