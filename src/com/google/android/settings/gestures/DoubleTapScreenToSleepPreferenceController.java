/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.gestures;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import com.android.settings.gestures.GesturePreferenceController;

/** Double tap the screen to turn it off. */
public class DoubleTapScreenToSleepPreferenceController extends GesturePreferenceController {
    private static final String PREF_KEY_VIDEO = "gesture_double_tap_screen_video";
    private static final String PREF_KEY = "gesture_double_tap_screen_to_sleep";
    private static final int ON = 1;
    private static final int OFF = 0;

    public DoubleTapScreenToSleepPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        // ???: stock reads config_supportDoubleTapSleep and then always reports the gesture as
        // unsupported; the condition R8 folded away is unknown.
        mContext.getResources()
                .getBoolean(com.android.internal.R.bool.config_supportDoubleTapSleep);
        return UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isSliceable() {
        return TextUtils.equals(getPreferenceKey(), PREF_KEY);
    }

    @Override
    public boolean isPublicSlice() {
        return true;
    }

    @Override
    protected String getVideoPrefKey() {
        return PREF_KEY_VIDEO;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(
                        mContext.getContentResolver(), Settings.Secure.DOUBLE_TAP_TO_SLEEP, OFF)
                == ON;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Secure.putInt(
                mContext.getContentResolver(),
                Settings.Secure.DOUBLE_TAP_TO_SLEEP,
                isChecked ? ON : OFF);
    }
}
