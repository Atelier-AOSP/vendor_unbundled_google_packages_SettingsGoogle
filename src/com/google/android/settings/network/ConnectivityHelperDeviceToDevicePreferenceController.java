/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network;

import android.content.Context;

import com.google.android.settings.R;

/** Preference controller for Connectivity Helper device-to-device connection info sharing. */
public class ConnectivityHelperDeviceToDevicePreferenceController
        extends ConnectivityHelperBasePreferenceController {
    private static final String LOG_TAG = "ch_d2d";
    private static final String KEY_D2D_NOTIFICATIONS = "d2d_notifications";

    public ConnectivityHelperDeviceToDevicePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public String getKeyName() {
        return KEY_D2D_NOTIFICATIONS;
    }

    @Override
    public String getLogTag() {
        return LOG_TAG;
    }

    @Override
    public boolean getDefaultValue() {
        return mContext.getResources()
                .getBoolean(R.bool.config_connectivity_helper_d2d_default_value);
    }

    @Override
    public boolean getDeviceSupport() {
        return mContext.getResources().getBoolean(R.bool.config_show_connectivity_helper_d2d);
    }
}
