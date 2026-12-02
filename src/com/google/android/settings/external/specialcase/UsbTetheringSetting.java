/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_DISABLED_DEPENDENT_SETTING;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_UNSUPPORTED;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;

import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.TetheringManager;

import com.android.settings.R;
import com.android.settings.Utils;
import com.android.settings.datausage.DataSaverBackend;
import com.android.settings.network.TetherEnabler;
import com.android.settings.network.tether.TetherSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** USB tethering, read only. */
public class UsbTetheringSetting implements Queryable {
    private static final String KEY = "usb_tethering";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final TetheringManager tetheringManager = context.getSystemService(TetheringManager.class);
        final String intent =
                getIntentString(
                        context,
                        KEY,
                        TetherSettings.class,
                        context.getString(R.string.usb_tethering_button_text),
                        0);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(tetheringManager))
                .add(AVAILABILITY, getAvailability(context, tetheringManager))
                .add(INTENT, intent)
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private int getCurrentValue(TetheringManager tetheringManager) {
        return TetherEnabler.isTethering(
                        getTetheringState(tetheringManager), TetheringManager.TETHERING_USB)
                ? 1
                : 0;
    }

    private int getTetheringState(TetheringManager tetheringManager) {
        final String[] tetheredIfaces = tetheringManager.getTetheredIfaces();
        final String[] usbRegexs = tetheringManager.getTetherableUsbRegexs();
        int tetheringState = TetherEnabler.TETHERING_OFF;
        for (String iface : tetheredIfaces) {
            for (String regex : usbRegexs) {
                if (iface.matches(regex)) {
                    tetheringState = TetherEnabler.TETHERING_USB_ON;
                }
            }
        }
        return tetheringState;
    }

    private int getAvailability(Context context, TetheringManager tetheringManager) {
        if (!shouldShow(tetheringManager)) {
            return AVAILABILITY_UNSUPPORTED;
        }
        return new DataSaverBackend(context).isDataSaverEnabled()
                ? AVAILABILITY_DISABLED_DEPENDENT_SETTING
                : AVAILABILITY_AVAILABLE;
    }

    private boolean shouldShow(TetheringManager tetheringManager) {
        final String[] usbRegexs = tetheringManager.getTetherableUsbRegexs();
        return usbRegexs != null && usbRegexs.length != 0 && !Utils.isMonkeyRunning();
    }
}
