/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_UNSUPPORTED;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.hardware.display.ColorDisplayManager;

import com.android.settings.R;
import com.android.settings.display.NightDisplaySettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Night Light. */
public class NightDisplaySetting implements Queryable {
    private static final String KEY = "night_display";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final int currentValue =
                context.getSystemService(ColorDisplayManager.class).isNightDisplayActivated()
                        ? 1
                        : 0;
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, getAvailability(context))
                .add(INTENT, getIntent(context))
                .add(ICON, getIconResource());
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        final ColorDisplayManager colorDisplayManager =
                context.getSystemService(ColorDisplayManager.class);
        final int currentValue = colorDisplayManager.isNightDisplayActivated() ? 1 : 0;
        final int availability = getAvailability(context);
        if (!shouldChangeValue(availability, currentValue, newValue)
                || !colorDisplayManager.setNightDisplayActivated(newValue == 1)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, getIntent(context))
                .add(ICON, getIconResource());
        return cursor;
    }

    private int getAvailability(Context context) {
        return ColorDisplayManager.isNightDisplayAvailable(context)
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                NightDisplaySettings.class,
                context.getString(R.string.night_display_title),
                R.string.menu_key_display);
    }

    private int getIconResource() {
        return com.android.internal.R.drawable.ic_qs_night_display_on;
    }
}
