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

import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.display.ScreenTimeoutSettings;
import com.android.settings.display.UtilsKt;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Screen attention, read only. */
public class ScreenAttentionSetting implements Queryable {
    private static final String KEY = "screen_attention";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final String intent =
                getIntentString(
                        context, KEY, ScreenTimeoutSettings.class, getScreenTitle(context), 0);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context))
                .add(AVAILABILITY, getAvailability(context))
                .add(INTENT, intent)
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private int getCurrentValue(Context context) {
        return Settings.Secure.getInt(
                                context.getContentResolver(), Settings.Secure.ADAPTIVE_SLEEP, 0)
                        != 0
                ? 1
                : 0;
    }

    private int getAvailability(Context context) {
        return UtilsKt.isAdaptiveSleepSupported(context)
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.adaptive_sleep_title);
    }
}
