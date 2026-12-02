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

import com.android.settings.R;
import com.android.settings.fuelgauge.batterysaver.BatterySaverSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;
import com.google.android.settings.fuelgauge.batterysaver.FlipendoUtils;

/** Extreme Battery Saver, read only. */
public class ExtremeBatterySaverSetting implements Queryable {
    private static final String KEY = "extreme_battery_saver";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final String intent =
                getIntentString(
                        context, KEY, BatterySaverSettings.class, getScreenTitle(context), 0);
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
        return FlipendoUtils.getFlipendoState(context).first ? 1 : 0;
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.battery_saver);
    }
}
