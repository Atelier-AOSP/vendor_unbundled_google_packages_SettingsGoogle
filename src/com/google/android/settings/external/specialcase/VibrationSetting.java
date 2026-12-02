/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;

import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.Vibrator;

import com.android.settings.R;
import com.android.settings.accessibility.HapticFeedbackIntensityPreferenceController.HapticFeedbackVibrationPreferenceConfig;
import com.android.settings.accessibility.VibrationSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Touch feedback vibration, read only. */
public class VibrationSetting implements Queryable {
    private static final String KEY = "vibration";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final String intent =
                getIntentString(context, KEY, VibrationSettings.class, getScreenTitle(context), 0);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context))
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, intent)
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private int getCurrentValue(Context context) {
        return new HapticFeedbackVibrationPreferenceConfig(context).readIntensity()
                        != Vibrator.VIBRATION_INTENSITY_OFF
                ? 1
                : 0;
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.accessibility_vibration_settings_title);
    }
}
