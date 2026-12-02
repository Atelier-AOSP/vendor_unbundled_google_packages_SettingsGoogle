/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.accessibility.AccessibilitySettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Color inversion. Stock sends no icon for it. */
public class ColorInversionSetting implements Queryable {
    private static final String KEY = "color_inversion";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context.getContentResolver()))
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, getIntent(context));
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final ContentResolver contentResolver = context.getContentResolver();
        final int currentValue = getCurrentValue(contentResolver);
        final String intent = getIntent(context);
        if (!shouldChangeValue(AVAILABILITY_AVAILABLE, currentValue, newValue)
                || !Settings.Secure.putInt(
                        contentResolver,
                        Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED,
                        newValue)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, intent);
        return cursor;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for display inversion. Expected 0 or 1, but found: "
                            + newValue);
        }
    }

    private int getCurrentValue(ContentResolver contentResolver) {
        return Settings.Secure.getInt(
                contentResolver, Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED, 0);
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                AccessibilitySettings.class,
                context.getString(R.string.accessibility_settings),
                R.string.menu_key_accessibility);
    }
}
