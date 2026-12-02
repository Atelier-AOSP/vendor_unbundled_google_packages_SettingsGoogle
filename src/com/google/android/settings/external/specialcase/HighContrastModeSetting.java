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
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.accessibility.TextReadingPreferenceFragment;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** High contrast text, read only. */
public class HighContrastModeSetting implements Queryable {
    private static final String KEY = "high_contrast_mode";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final String intent =
                getIntentString(
                        context,
                        KEY,
                        TextReadingPreferenceFragment.class,
                        getScreenTitle(context),
                        R.string.menu_key_accessibility);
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
        return Settings.Secure.getInt(
                                context.getContentResolver(),
                                Settings.Secure.ACCESSIBILITY_HIGH_TEXT_CONTRAST_ENABLED,
                                0)
                        == 1
                ? 1
                : 0;
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.accessibility_text_reading_options_title);
    }
}
