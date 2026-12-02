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

import com.android.settings.R;
import com.android.settings.datausage.DataSaverBackend;
import com.android.settings.datausage.DataUsageSummary;
import com.android.settings.datausage.DataUsageUtils;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Data Saver. */
public class DataSaverSetting implements Queryable {
    private static final String KEY = "data_saver";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(new DataSaverBackend(context)))
                .add(AVAILABILITY, getAvailability(context))
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_data_usage);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final DataSaverBackend dataSaverBackend = new DataSaverBackend(context);
        final int currentValue = getCurrentValue(dataSaverBackend);
        final int availability = getAvailability(context);
        if (shouldChangeValue(availability, currentValue, newValue)) {
            dataSaverBackend.setDataSaverEnabled(newValue == 1);
        } else {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_data_usage);
        return cursor;
    }

    private int getCurrentValue(DataSaverBackend dataSaverBackend) {
        return dataSaverBackend.isDataSaverEnabled() ? 1 : 0;
    }

    private int getAvailability(Context context) {
        return DataUsageUtils.hasMobileData(context)
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for data saver. Expected 0 or 1, but found: " + newValue);
        }
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                DataUsageSummary.class,
                context.getString(R.string.data_usage_summary_title),
                R.string.menu_key_network);
    }
}
