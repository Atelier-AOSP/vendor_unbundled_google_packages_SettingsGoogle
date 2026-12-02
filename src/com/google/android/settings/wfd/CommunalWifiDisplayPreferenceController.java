/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.wfd;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.wfd.WifiDisplaySettings;

/** Shows the cast entry on the communal settings page when Wi-Fi display is available. */
public class CommunalWifiDisplayPreferenceController extends BasePreferenceController {

    public CommunalWifiDisplayPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return WifiDisplaySettings.isAvailable(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
