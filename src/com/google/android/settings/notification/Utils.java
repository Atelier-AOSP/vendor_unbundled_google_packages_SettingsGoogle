/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Slog;

/** Helpers for showing the vibration pattern paired with a ringtone (Pixel Haptics). */
public abstract class Utils {
    private static final String TAG = "Utils";
    private static final String HAPTICS_AUTHORITY = "com.google.android.apps.haptics.provider";
    private static final String METHOD_GET_VIBRATION_TITLE = "get_vibration_title";
    private static final String EXTRA_REQUESTED_TYPE = "extra_requested_type";
    private static final String EXTRA_HAS_HAPTIC_CHANNEL = "extra_has_haptic_channel";
    private static final String EXTRA_VIBRATION_TITLE = "extra_vibration_title";

    public static String queryVibrationTitleFromRingtoneUri(
            Context context, Uri ringtoneUri, int ringtoneType) {
        if (ringtoneUri == null) {
            return null;
        }
        Bundle extras = new Bundle();
        extras.putInt(EXTRA_REQUESTED_TYPE, ringtoneType);
        extras.putBoolean(
                EXTRA_HAS_HAPTIC_CHANNEL, RingtoneManager.hasHapticChannels(context, ringtoneUri));
        Bundle result =
                context.getContentResolver()
                        .call(
                                HAPTICS_AUTHORITY,
                                METHOD_GET_VIBRATION_TITLE,
                                ringtoneUri.toString(),
                                extras);
        if (result == null) {
            return "";
        }
        String title = result.getString(EXTRA_VIBRATION_TITLE);
        if (title == null) {
            Slog.w(TAG, "receive null title in bundle");
        }
        return title;
    }

    public static String formatSoundVibrationSummary(String soundTitle, String vibrationTitle) {
        if (TextUtils.isEmpty(vibrationTitle)) {
            return soundTitle;
        }
        return soundTitle + " / " + vibrationTitle;
    }
}
