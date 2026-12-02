/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.UserHandle;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.display.ScreenTimeoutSettings;
import com.android.settings.slices.SliceData;
import com.android.settingslib.RestrictedLockUtilsInternal;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Screen timeout, read only. */
public class ScreenTimeoutSetting implements Queryable {
    private static final String KEY = "screen_timeout";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        // Stock highlights the Connected devices menu entry here.
        final String intent =
                getIntentString(
                        context,
                        KEY,
                        ScreenTimeoutSettings.class,
                        context.getString(R.string.screen_timeout),
                        R.string.menu_key_connected_devices);
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context))
                .add(AVAILABILITY, AVAILABILITY_AVAILABLE)
                .add(INTENT, intent)
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private long getCurrentValue(Context context) {
        return Math.min(getCurrentScreenTimeout(context), getMaxScreenTimeout(context));
    }

    private long getCurrentScreenTimeout(Context context) {
        return Settings.System.getLong(
                context.getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT,
                ScreenTimeoutSettings.FALLBACK_SCREEN_TIMEOUT_VALUE);
    }

    private long getMaxScreenTimeout(Context context) {
        if (RestrictedLockUtilsInternal.checkIfMaximumTimeToLockIsSet(context) != null) {
            final DevicePolicyManager devicePolicyManager =
                    context.getSystemService(DevicePolicyManager.class);
            if (devicePolicyManager != null) {
                return devicePolicyManager.getMaximumTimeToLock(
                        /* admin= */ null, UserHandle.myUserId());
            }
        }
        return Long.MAX_VALUE;
    }
}
