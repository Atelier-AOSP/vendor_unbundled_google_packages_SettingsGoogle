/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external;

import android.net.Uri;

/** Contract of {@link ExternalSettingsProvider}. */
public abstract class ExternalSettingsContract {
    // R8 inlined the column names and availability values, so these names are reconstructed.
    public static final String EXISTING_VALUE = "existing_value";
    public static final String NEW_VALUE = "newValue";
    public static final String AVAILABILITY = "availability";
    public static final String INTENT = "intent";
    public static final String ICON = "icon";
    public static final String DEPENDENT_SETTING = "dependent_setting";
    public static final String MIN_VALUE = "min_value";
    public static final String MAX_VALUE = "max_value";
    public static final String SUPPORTED_VALUES = "supported_values";
    public static final String SIGNAL_KEY = "signal_key";
    public static final String SIGNAL_VALUE = "signal_value";

    public static final int AVAILABILITY_AVAILABLE = 0;
    public static final int AVAILABILITY_DISABLED_DEPENDENT_SETTING = 1;
    public static final int AVAILABILITY_UNSUPPORTED = 2;
    // Only used when the accessibility service is not installed.
    public static final int AVAILABILITY_NOT_INSTALLED = 4; // ???
    public static final int AVAILABILITY_DISABLED_FOR_USER = 6;

    public static final String DEPENDENT_SETTING_AIRPLANE_MODE = "airplane_mode";

    private static Uri CONTENT_BASE_URI =
            Uri.parse("content://" + ExternalSettingsProvider.AUTHORITY);
    public static final Uri SETTINGS_MANAGER_URI =
            Uri.withAppendedPath(CONTENT_BASE_URI, ExternalSettingsProvider.SETTINGS_MANAGER_PATH);
    public static final Uri DEVICE_SIGNALS_URI =
            Uri.withAppendedPath(CONTENT_BASE_URI, ExternalSettingsProvider.SIGNALS_PATH);

    public static final String[] EXTERNAL_SETTINGS_QUERY_COLUMNS = {
        EXISTING_VALUE, AVAILABILITY, INTENT, ICON, DEPENDENT_SETTING
    };

    public static final String[] EXTERNAL_SETTINGS_QUERY_RANGE_COLUMNS = {
        EXISTING_VALUE, AVAILABILITY, INTENT, MIN_VALUE, MAX_VALUE, ICON, DEPENDENT_SETTING
    };

    public static final String[] EXTERNAL_SETTINGS_QUERY_COLUMNS_WITH_SUPPORTED_VALUES = {
        EXISTING_VALUE, AVAILABILITY, INTENT, ICON, SUPPORTED_VALUES, DEPENDENT_SETTING
    };

    public static final String[] EXTERNAL_SETTINGS_UPDATE_COLUMNS = {
        NEW_VALUE, EXISTING_VALUE, AVAILABILITY, INTENT, ICON, DEPENDENT_SETTING
    };

    public static final String[] DEVICE_SIGNALS_COLUMNS = {SIGNAL_KEY, SIGNAL_VALUE};
}
