/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_FOR_USER;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.Manifest;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.UserManager;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.location.LocationSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Location. */
public class LocationSetting implements Queryable {
    private static final String KEY = "location";
    private static final String ACTION_MODE_CHANGING =
            "com.android.settings.location.MODE_CHANGING";
    private static final String EXTRA_CURRENT_MODE = "CURRENT_MODE";
    private static final String EXTRA_NEW_MODE = "NEW_MODE";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context))
                .add(AVAILABILITY, getAvailability(context))
                .add(INTENT, getIntent(context))
                .add(ICON, getIconResource());
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final int currentValue = getCurrentValue(context);
        final int availability = getAvailability(context);
        if (!shouldChangeValue(availability, currentValue, newValue)
                || !updateLocationMode(context, currentValue, newValue)) {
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
        return context.getSystemService(UserManager.class)
                        .hasUserRestriction(UserManager.DISALLOW_SHARE_LOCATION)
                ? AVAILABILITY_DISABLED_FOR_USER
                : AVAILABILITY_AVAILABLE;
    }

    private int getCurrentValue(Context context) {
        return Settings.Secure.getIntForUser(
                                context.getContentResolver(),
                                Settings.Secure.LOCATION_MODE,
                                Settings.Secure.LOCATION_MODE_OFF,
                                ActivityManager.getCurrentUser())
                        != Settings.Secure.LOCATION_MODE_OFF
                ? 1
                : 0;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for location toggle. Expected 0 or 1, but found: "
                            + newValue);
        }
    }

    // Stock writes the 0/1 toggle value straight into Settings.Secure.LOCATION_MODE.
    private boolean updateLocationMode(Context context, int currentValue, int newValue) {
        final Intent intent = new Intent(ACTION_MODE_CHANGING);
        intent.putExtra(EXTRA_CURRENT_MODE, currentValue);
        intent.putExtra(EXTRA_NEW_MODE, newValue);
        context.sendBroadcast(intent, Manifest.permission.WRITE_SECURE_SETTINGS);
        return Settings.Secure.putInt(
                context.getContentResolver(), Settings.Secure.LOCATION_MODE, newValue);
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                LocationSettings.class,
                context.getString(R.string.location_settings_title),
                R.string.menu_key_location);
    }

    private int getIconResource() {
        return com.android.internal.R.drawable.ic_signal_location;
    }
}
