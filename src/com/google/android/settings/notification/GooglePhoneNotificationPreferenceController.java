/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.media.RingtoneManager;

import com.android.settings.R;

/** Pixel default notification sound entry. */
public class GooglePhoneNotificationPreferenceController extends BaseRingtonePreferenceController {

    public GooglePhoneNotificationPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isVibrationSupported()
                        && mContext.getResources()
                                .getBoolean(R.bool.config_show_notification_ringtone)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public int getRingtoneType() {
        return RingtoneManager.TYPE_NOTIFICATION;
    }

    @Override
    public boolean isVibrationSupported() {
        return mContext.getResources()
                .getBoolean(com.android.internal.R.bool.config_ringtoneVibrationSettingsSupported);
    }
}
