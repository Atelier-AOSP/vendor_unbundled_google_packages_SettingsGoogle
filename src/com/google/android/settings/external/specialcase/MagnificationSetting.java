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

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;

import com.android.settings.R;
import com.android.settings.accessibility.AccessibilitySettings;
import com.android.settings.slices.SliceData;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

/** A magnification shortcut toggle. */
public class MagnificationSetting implements Queryable {
    public static final String KEY_MAGNIFY_GESTURE = "magnify_gesture";
    private static final String MAGNIFICATION_PREFERENCE_SCREEN_KEY =
            "magnification_preference_screen";

    private final String mKey;
    private final String mSecureKey;

    public MagnificationSetting(String key, String secureKey) {
        mKey = key;
        mSecureKey = secureKey;
    }

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(
                        EXISTING_VALUE,
                        Settings.Secure.getInt(context.getContentResolver(), mSecureKey, 0))
                .add(AVAILABILITY, getAvailability())
                .add(INTENT, getIntent(context))
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final ContentResolver contentResolver = context.getContentResolver();
        final int currentValue = Settings.Secure.getInt(contentResolver, mSecureKey, 0);
        final int availability = getAvailability();
        if (!shouldChangeValue(availability, currentValue, newValue)
                || !Settings.Secure.putInt(contentResolver, mSecureKey, newValue)) {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, getIntent(context))
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for magnification settings. Expected 0 or 1, but found: "
                            + newValue);
        }
    }

    private int getAvailability() {
        // Stock compares the key by reference; InlineSettings passes the same constant.
        return KEY_MAGNIFY_GESTURE.equals(mKey)
                        || AccessibilityManager.isAccessibilityButtonSupported()
                ? AVAILABILITY_AVAILABLE
                : AVAILABILITY_UNSUPPORTED;
    }

    private String getIntent(Context context) {
        return getIntentString(
                context,
                MAGNIFICATION_PREFERENCE_SCREEN_KEY,
                AccessibilitySettings.class,
                context.getString(R.string.accessibility_settings_title),
                R.string.menu_key_accessibility);
    }
}
