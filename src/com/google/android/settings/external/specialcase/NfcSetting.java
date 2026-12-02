/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_UNSUPPORTED;
import static com.google.android.settings.external.ExternalSettingsContract.DEPENDENT_SETTING;
import static com.google.android.settings.external.ExternalSettingsContract.DEPENDENT_SETTING_AIRPLANE_MODE;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.nfc.NfcAdapter;

import com.android.settings.R;
import com.android.settings.connecteddevice.ConnectedDeviceDashboardFragment;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** NFC. */
public class NfcSetting implements Queryable {
    private static final String KEY = "nfc";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(context);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getNfcStatus(nfcAdapter))
                .add(AVAILABILITY, getAvailability(nfcAdapter))
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_wireless)
                .add(DEPENDENT_SETTING, DEPENDENT_SETTING_AIRPLANE_MODE);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        final NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(context);
        final int currentValue = getNfcStatus(nfcAdapter);
        final int availability = getAvailability(nfcAdapter);
        if (!shouldChangeValue(availability, currentValue, newValue)
                || nfcAdapter == null
                || !setNfcEnabled(nfcAdapter, newValue)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, getIntent(context))
                .add(ICON, R.drawable.ic_settings_wireless)
                .add(DEPENDENT_SETTING, DEPENDENT_SETTING_AIRPLANE_MODE);
        return cursor;
    }

    private static boolean setNfcEnabled(NfcAdapter nfcAdapter, int newValue) {
        return (newValue == 1 && nfcAdapter.enable()) || (newValue == 0 && nfcAdapter.disable());
    }

    private static int getAvailability(NfcAdapter nfcAdapter) {
        return nfcAdapter == null ? AVAILABILITY_UNSUPPORTED : AVAILABILITY_AVAILABLE;
    }

    private static int getNfcStatus(NfcAdapter nfcAdapter) {
        return nfcAdapter != null && nfcAdapter.isEnabled() ? 1 : 0;
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                ConnectedDeviceDashboardFragment.class,
                context.getString(R.string.connected_devices_dashboard_title),
                R.string.menu_key_connected_devices);
    }
}
