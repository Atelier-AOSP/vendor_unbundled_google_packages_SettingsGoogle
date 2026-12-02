/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external.specialcase;

import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_AVAILABLE;
import static com.google.android.settings.external.ExternalSettingsContract.AVAILABILITY_NOT_INSTALLED;
import static com.google.android.settings.external.ExternalSettingsContract.EXISTING_VALUE;
import static com.google.android.settings.external.ExternalSettingsContract.ICON;
import static com.google.android.settings.external.ExternalSettingsContract.INTENT;
import static com.google.android.settings.external.ExternalSettingsContract.NEW_VALUE;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;

import com.android.settings.R;
import com.android.settings.accessibility.AccessibilitySettings;
import com.android.settings.slices.SliceData;
import com.android.settingslib.accessibility.AccessibilityUtils;

import com.google.android.settings.external.ExternalSettingsContract;
import com.google.android.settings.external.Queryable;

import java.util.List;

/** An accessibility service toggle. */
public class AccessibilitySetting implements Queryable {
    private final String mKey;
    private final String mServiceName;
    private final ComponentName mComponentName;

    public AccessibilitySetting(String key, String serviceName) {
        mServiceName = serviceName;
        mKey = key;
        mComponentName = ComponentName.unflattenFromString(serviceName);
    }

    public Cursor getAccessCursor(Context context, SliceData sliceData) {
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_QUERY_COLUMNS);
        cursor.newRow()
                .add(EXISTING_VALUE, getCurrentValue(context))
                .add(AVAILABILITY, getAvailability(context))
                .add(INTENT, getIntent(context))
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    @Override
    public Cursor getUpdateCursor(Context context, SliceData sliceData, int newValue) {
        validateInput(newValue);
        final int currentValue = getCurrentValue(context);
        final int availability = getAvailability(context);
        final String intent = getIntent(context);
        if (shouldChangeValue(availability, currentValue, newValue)) {
            AccessibilityUtils.setAccessibilityServiceState(context, mComponentName, newValue == 1);
        } else {
            newValue = currentValue;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.EXTERNAL_SETTINGS_UPDATE_COLUMNS);
        cursor.newRow()
                .add(NEW_VALUE, newValue)
                .add(EXISTING_VALUE, currentValue)
                .add(AVAILABILITY, availability)
                .add(INTENT, intent)
                .add(ICON, Resources.ID_NULL);
        return cursor;
    }

    private void validateInput(int newValue) {
        if (newValue != 1 && newValue != 0) {
            throw new IllegalArgumentException(
                    "Unexpected value for Accessibility:"
                            + mKey
                            + ". Expected 0 or 1, but found: "
                            + newValue);
        }
    }

    private int getCurrentValue(Context context) {
        final boolean accessibilityEnabled =
                Settings.Secure.getInt(
                                context.getContentResolver(),
                                Settings.Secure.ACCESSIBILITY_ENABLED,
                                0)
                        == 1;
        return accessibilityEnabled
                        && AccessibilityUtils.getEnabledServicesFromSettings(context)
                                .contains(mComponentName)
                ? 1
                : 0;
    }

    private int getAvailability(Context context) {
        final List<AccessibilityServiceInfo> services =
                context.getSystemService(AccessibilityManager.class)
                        .getInstalledAccessibilityServiceList();
        for (AccessibilityServiceInfo service : services) {
            if (mComponentName.equals(service.getComponentName())) {
                return AVAILABILITY_AVAILABLE;
            }
        }
        return AVAILABILITY_NOT_INSTALLED;
    }

    private String getIntent(Context context) {
        // Stock passes the service name as the key to highlight.
        return getIntentString(
                context,
                mServiceName,
                AccessibilitySettings.class,
                context.getString(R.string.accessibility_settings),
                R.string.menu_key_accessibility);
    }
}
