/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.utils.ThreadUtils;

/** Ringtone entry whose summary also names the paired vibration pattern. */
public abstract class BaseRingtonePreferenceController extends BasePreferenceController {
    private static final String TAG = "BaseRingtonePreferenceController";

    public BaseRingtonePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    /** Returns the {@link RingtoneManager} type of the ringtone. */
    public abstract int getRingtoneType();

    public abstract boolean isVibrationSupported();

    @Override
    public void updateState(Preference preference) {
        ThreadUtils.postOnBackgroundThread(() -> updateSummary(preference));
    }

    private void updateSummary(Preference preference) {
        String summary = getRingtoneSummary(mContext, getRingtoneType(), isVibrationSupported());
        if (summary != null) {
            ThreadUtils.postOnMainThread(() -> preference.setSummary(summary));
        }
    }

    static String getRingtoneSummary(Context context, int ringtoneType, boolean withVibration) {
        Uri ringtoneUri = RingtoneManager.getActualDefaultRingtoneUri(context, ringtoneType);
        String ringtoneTitle =
                Ringtone.getTitle(
                        context,
                        ringtoneUri,
                        /* followSettingsUri= */ false,
                        /* allowRemote= */ true);
        String vibrationTitle = "";
        if (withVibration) {
            try {
                vibrationTitle =
                        Utils.queryVibrationTitleFromRingtoneUri(
                                context, ringtoneUri, ringtoneType);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "Error getting ringtone summary.", e);
            }
        }
        return Utils.formatSoundVibrationSummary(ringtoneTitle, vibrationTitle);
    }
}
