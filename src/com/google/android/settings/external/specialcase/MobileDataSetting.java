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
import com.android.settings.datausage.DataUsageSummary;
import com.android.settings.slices.SliceData;
import com.android.settingslib.net.DataUsageController;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Mobile data. */
public class MobileDataSetting implements Queryable {
    private static final String KEY = "mobile_data";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final DataUsageController dataUsageController = new DataUsageController(context);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(dataUsageController))
                .add(AVAILABILITY, getAvailability(dataUsageController))
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_network_cell);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final DataUsageController dataUsageController = new DataUsageController(context);
        final int currentValue = getCurrentValue(dataUsageController);
        final int availability = getAvailability(dataUsageController);
        if (shouldChangeValue(availability, currentValue, newValue)) {
            dataUsageController.setMobileDataEnabled(newValue == 1);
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
                .add(ICON, R.drawable.ic_network_cell);
        return cursor;
    }

    private int getAvailability(DataUsageController dataUsageController) {
        return dataUsageController.isMobileDataSupported()
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private int getCurrentValue(DataUsageController dataUsageController) {
        return dataUsageController.isMobileDataEnabled() ? 1 : 0;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for mobile data mode. Expected 0 or 1, but found: "
                            + newValue);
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
