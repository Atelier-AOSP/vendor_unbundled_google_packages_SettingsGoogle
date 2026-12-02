/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_DEPENDENT_SETTING;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_FOR_USER;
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
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.network.TetherPreferenceController;
import com.android.settings.network.tether.TetherSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Wi-Fi hotspot. */
public class HotspotSetting implements Queryable {
    private static final String KEY = "enable_wifi_ap";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        return createQueryCursor(
                getCurrentValue(context.getSystemService(WifiManager.class)),
                getAvailability(context, context.getSystemService(ConnectivityManager.class)),
                getIntent(context),
                R.drawable.ic_hotspot);
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final int currentValue = getCurrentValue(context.getSystemService(WifiManager.class));
        final ConnectivityManager connectivityManager =
                context.getSystemService(ConnectivityManager.class);
        final int availability = getAvailability(context, connectivityManager);
        final String intent = getIntent(context);
        if (shouldChangeValue(availability, currentValue, newValue)) {
            updateHotspot(connectivityManager, newValue);
        } else {
            newValue = currentValue;
        }
        return createUpdateCursor(
                currentValue, availability, intent, R.drawable.ic_hotspot, newValue);
    }

    public static Cursor createQueryCursor(
            int currentValue, int availability, String intent, int icon) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, intent)
                .add(ICON, icon)
                .add(DEPENDENT_SETTING, DEPENDENT_SETTING_AIRPLANE_MODE);
        return cursor;
    }

    public static Cursor createUpdateCursor(
            int currentValue, int availability, String intent, int icon, int newValue) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, intent)
                .add(ICON, icon)
                .add(DEPENDENT_SETTING, DEPENDENT_SETTING_AIRPLANE_MODE);
        return cursor;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for hotspot mode. Expected 0 or 1, but found: " + newValue);
        }
    }

    private int getAvailability(Context context, ConnectivityManager connectivityManager) {
        if (TetherPreferenceController.isTetherConfigDisallowed(context)) {
            return AVAILABILITY_DISABLED_FOR_USER;
        }
        if (Settings.Global.getInt(
                        context.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0)
                == 1) {
            return AVAILABILITY_DISABLED_DEPENDENT_SETTING;
        }
        return connectivityManager.isTetheringSupported()
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private void updateHotspot(ConnectivityManager connectivityManager, int newValue) {
        if (newValue == 1) {
            connectivityManager.startTethering(
                    ConnectivityManager.TETHERING_WIFI,
                    /* showProvisioningUi= */ true,
                    new ConnectivityManager.OnStartTetheringCallback() {});
        } else {
            connectivityManager.stopTethering(ConnectivityManager.TETHERING_WIFI);
        }
    }

    private int getCurrentValue(WifiManager wifiManager) {
        return wifiManager.getWifiApState() == WifiManager.WIFI_AP_STATE_ENABLED ? 1 : 0;
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                KEY,
                TetherSettings.class,
                context.getString(R.string.network_dashboard_title),
                R.string.menu_key_network);
    }
}
