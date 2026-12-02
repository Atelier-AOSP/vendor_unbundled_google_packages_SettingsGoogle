/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

import com.google.android.settings.R;

public class TouchSensitivitySettingsPreferenceController extends BasePreferenceController {

    public TouchSensitivitySettingsPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return mContext.getResources().getBoolean(R.bool.config_show_touch_sensitivity)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }
}
