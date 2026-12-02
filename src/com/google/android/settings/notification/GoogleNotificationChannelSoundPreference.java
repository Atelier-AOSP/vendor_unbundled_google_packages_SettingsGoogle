/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;

import com.android.settings.notification.app.NotificationSoundPreference;

import com.google.android.settings.R;

/** Notification channel sound picker that can also name the paired vibration pattern. */
public class GoogleNotificationChannelSoundPreference extends NotificationSoundPreference {
    private static final String TAG = "GoogleNotificationChannelSoundPreference";
    private static final String EXTRA_FORCE_DISABLE_VIBRATION_PAGE =
            "extra_force_disable_vibration_page";
    // ???: requested vibration type 0 has no named constant.
    private static final int VIBRATION_TYPE_UNSPECIFIED = 0;

    private final Context mContext;

    public GoogleNotificationChannelSoundPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        mContext = context;
        if (isVibrationSupported()) {
            setTitle(R.string.phone_notification_channel_sound_title);
        }
    }

    private boolean isVibrationSupported() {
        // ???: stock always returns false here; the check R8 folded away is unknown.
        return false;
    }

    @Override
    public void onPrepareRingtonePickerIntent(Intent ringtonePickerIntent) {
        super.onPrepareRingtonePickerIntent(ringtonePickerIntent);
        if (!isVibrationSupported()) {
            ringtonePickerIntent.putExtra(EXTRA_FORCE_DISABLE_VIBRATION_PAGE, true);
        }
    }

    @Override
    protected String generateRingtoneTitle(Uri uri) {
        String ringtoneTitle = super.generateRingtoneTitle(uri);
        if (!isVibrationSupported() || uri == null) {
            return ringtoneTitle;
        }
        String vibrationTitle;
        try {
            vibrationTitle =
                    Utils.queryVibrationTitleFromRingtoneUri(
                            mContext, uri, VIBRATION_TYPE_UNSPECIFIED);
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Error getting notification summary.", e);
            vibrationTitle = "";
        }
        return Utils.formatSoundVibrationSummary(ringtoneTitle, vibrationTitle);
    }
}
