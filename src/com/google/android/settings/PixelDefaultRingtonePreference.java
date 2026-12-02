/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings;

import android.content.Context;
import android.net.Uri;
import android.util.AttributeSet;

import androidx.annotation.VisibleForTesting;

import com.android.internal.util.VibrationStatsWriter;
import com.android.settings.DefaultRingtonePreference;

/** Default ringtone picker that logs saved custom vibration patterns. */
public class PixelDefaultRingtonePreference extends DefaultRingtonePreference {

    public PixelDefaultRingtonePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onSaveRingtone(Uri ringtoneUri) {
        super.onSaveRingtone(ringtoneUri);
        logCustomVibrationPatternSavedEvent(getRingtoneType(), ringtoneUri);
    }

    @VisibleForTesting
    void logCustomVibrationPatternSavedEvent(int ringtoneType, Uri ringtoneUri) {
        VibrationStatsWriter.getInstance(getContext())
                .logCustomVibrationPatternEventIfNeeded(
                        VibrationStatsWriter.VIBRATION_PATTERN_SAVED, ringtoneType, ringtoneUri);
    }
}
