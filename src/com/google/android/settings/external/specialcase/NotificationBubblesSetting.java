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

import android.app.ActivityManager;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.notification.BubbleNotificationSettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** Notification bubbles, read only. */
public class NotificationBubblesSetting implements Queryable {
    private static final String KEY = "notification_bubbles";

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final String intent =
                getIntentString(
                        context, KEY, BubbleNotificationSettings.class, getScreenTitle(context), 0);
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
        return Settings.Global.getInt(
                                context.getContentResolver(),
                                Settings.Global.NOTIFICATION_BUBBLES,
                                /* def= */ 1)
                        == 1
                ? 1
                : 0;
    }

    private int getAvailability(Context context) {
        return context.getSystemService(ActivityManager.class).isLowRamDevice()
                ? AVAILABILITY_UNSUPPORTED
                : AVAILABILITY_AVAILABLE;
    }

    private String getScreenTitle(Context context) {
        return context.getString(R.string.bubbles_app_toggle_title);
    }
}
