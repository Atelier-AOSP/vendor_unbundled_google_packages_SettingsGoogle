/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.wifi.WifiManager;

import com.android.settings.R;
import com.android.settings.network.NetworkProviderSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** The main Wi-Fi toggle. */
public class WifiSetting implements Queryable {
    private static final String KEY = "master_wifi_toggle";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final int currentValue =
                context.getSystemService(WifiManager.class).isWifiEnabled() ? 1 : 0;
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_wireless);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        final WifiManager wifiManager = context.getSystemService(WifiManager.class);
        final int currentValue = wifiManager.isWifiEnabled() ? 1 : 0;
        if (!shouldChangeValue(AVAILABILITY_AVAILABLE, currentValue, newValue)
                || !wifiManager.setWifiEnabled(newValue == 1)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_wireless);
        return cursor;
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                NetworkProviderSettings.class,
                context.getString(R.string.wifi_settings),
                R.string.menu_key_network);
    }
}
