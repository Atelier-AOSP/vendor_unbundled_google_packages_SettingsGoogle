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

import com.android.settings.display.ScreenTimeoutSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.R;
import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Adaptive (contextual) screen timeout, read only. */
public class AdaptiveTimeoutSetting implements Queryable {
    private static final String KEY = "adaptive_timeout";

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
                                context.getContentResolver(),
                                Settings.Secure.CONTEXTUAL_SCREEN_TIMEOUT_ENABLED,
                                0)
                        != 0
                ? 1
                : 0;
    }

    private int getAvailability(Context context) {
        return isContextualTimeoutSupported(context)
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private boolean isContextualTimeoutSupported(Context context) {
        // ??? Stock then reads ContextualTimeoutPreferenceController's Supplier<Boolean>, which
        // R8 folded to true.
        return context.getResources()
                .getBoolean(R.bool.config_early_screen_timeout_detector_enabled);
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.contextual_timeout_title);
    }
}
