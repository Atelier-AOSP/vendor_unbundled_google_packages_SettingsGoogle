/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.android.settings.overlay.FeatureFactory;
import com.android.settings.slices.SliceData;
import com.android.settingslib.core.instrumentation.SharedPreferencesLogger;

import com.google.android.settings.external.specialcase.SliceBasedSetting;

/** Routes {@link ExternalSettingsProvider} requests to the setting they name. */
public abstract class ExternalSettingsManager {
    private static final String QUERY_PARAMETER_NEW_SETTING_VALUE = "new_setting_value";
    private static final int UNKNOWN_VALUE = -1;

    public static String getNewSettingValueQueryParameter(Uri uri) {
        return uri.getQueryParameter(QUERY_PARAMETER_NEW_SETTING_VALUE);
    }

    public static Cursor getAccessCursorForSpecialSetting(
            Context context, String callingPackage, String key, SliceData sliceData) {
        final Cursor cursor;
        switch (key) {
            case "ambient_display_notification":
            case "gesture_pick_up":
            case "ambient_display_always_on":
            case "auto_rotate":
            case "gesture_assist":
            case "notification_badging":
            case "airplane_mode":
            case "auto_brightness":
            case "gesture_swipe_down_fingerprint":
            case "gesture_double_twist":
            case "gesture_double_tap_power":
            case "gesture_double_tap_screen":
                cursor = new SliceBasedSetting().getAccessCursor(context, sliceData);
                break;
            case "auto_rotate_face_detection":
                cursor =
                        InlineSettings.AUTO_ROTATE_FACE_DETECTION_SETTING.getAccessCursor(
                                context, sliceData);
                break;
            case "bold_text":
                cursor = InlineSettings.BOLD_TEXT_SETTING.getAccessCursor(context, sliceData);
                break;
            case "color_inversion":
                cursor = InlineSettings.COLOR_INVERSION_SETTING.getAccessCursor(context, sliceData);
                break;
            case "data_saver":
                cursor = InlineSettings.DATA_SAVER_SETTING.getAccessCursor(context, sliceData);
                break;
            case "extreme_battery_saver":
                cursor =
                        InlineSettings.EXTREME_BATTERY_SAVER_SETTING.getAccessCursor(
                                context, sliceData);
                break;
            case "developer_options":
                cursor =
                        InlineSettings.DEVELOPER_OPTIONS_SETTING.getAccessCursor(
                                context, sliceData);
                break;
            case "high_contrast_mode":
                cursor =
                        InlineSettings.HIGH_CONTRAST_MODE_SETTING.getAccessCursor(
                                context, sliceData);
                break;
            case "enable_wifi_ap":
                cursor = InlineSettings.HOTSPOT_SETTING.getAccessCursor(context, sliceData);
                break;
            case "location":
                cursor = InlineSettings.LOCATION_SETTING.getAccessCursor(context, sliceData);
                break;
            case "magnify_gesture":
                cursor = InlineSettings.MAGNIFY_GESTURE_SETTING.getAccessCursor(context, sliceData);
                break;
            case "magnify_navbar":
                cursor = InlineSettings.MAGNIFY_NAVBAR_SETTING.getAccessCursor(context, sliceData);
                break;
            case "mobile_data":
                cursor = InlineSettings.MOBILE_DATA_SETTING.getAccessCursor(context, sliceData);
                break;
            case "notification_bubbles":
                cursor =
                        InlineSettings.NOTIFICATION_BUBBLES_SETTING.getAccessCursor(
                                context, sliceData);
                break;
            case "nfc":
                cursor = InlineSettings.NFC_SETTING.getAccessCursor(context, sliceData);
                break;
            case "night_display":
                cursor = InlineSettings.NIGHTDISPLAY_SETTING.getAccessCursor(context, sliceData);
                break;
            case "adaptive_timeout":
                cursor =
                        InlineSettings.ADAPTIVE_TIMEOUT_SETTING.getAccessCursor(context, sliceData);
                break;
            case "screen_attention":
                cursor =
                        InlineSettings.SCREEN_ATTENTION_SETTING.getAccessCursor(context, sliceData);
                break;
            case "screen_timeout":
                cursor = InlineSettings.SCREEN_TIMEOUT_SETTING.getAccessCursor(context, sliceData);
                break;
            case "talkback":
                cursor = InlineSettings.TALKBACK_SETTING.getAccessCursor(context, sliceData);
                break;
            case "usb_tethering":
                cursor = InlineSettings.USB_TETHERING_SETTING.getAccessCursor(context, sliceData);
                break;
            case "vibration":
                cursor = InlineSettings.VIBRATION_SETTING.getAccessCursor(context, sliceData);
                break;
            case "master_wifi_toggle":
                cursor = InlineSettings.WIFI_SETTING.getAccessCursor(context, sliceData);
                break;
            default:
                cursor = null;
                break;
        }
        if (cursor != null && cursor.moveToFirst()) {
            final int columnIndex = cursor.getColumnIndex(ExternalSettingsContract.EXISTING_VALUE);
            final int value = columnIndex >= 0 ? cursor.getInt(columnIndex) : UNKNOWN_VALUE;
            logAccessSetting(context, callingPackage, key, value);
            return cursor;
        }
        throw new IllegalArgumentException("Invalid access special case key: ".concat(key));
    }

    public static Cursor getUpdateCursorForSpecialSetting(
            Context context,
            String callingPackage,
            String key,
            String newValue,
            SliceData sliceData) {
        final Cursor cursor;
        switch (key) {
            case "ambient_display_notification":
            case "gesture_pick_up":
            case "ambient_display_always_on":
            case "auto_rotate":
            case "gesture_assist":
            case "notification_badging":
            case "airplane_mode":
            case "auto_brightness":
            case "gesture_swipe_down_fingerprint":
            case "gesture_double_twist":
            case "gesture_double_tap_power":
            case "gesture_double_tap_screen":
                cursor = new SliceBasedSetting().getUpdateCursor(context, sliceData, newValue);
                break;
            case "color_inversion":
                cursor =
                        InlineSettings.COLOR_INVERSION_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "data_saver":
                cursor =
                        InlineSettings.DATA_SAVER_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "enable_wifi_ap":
                cursor =
                        InlineSettings.HOTSPOT_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "location":
                cursor =
                        InlineSettings.LOCATION_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "magnify_gesture":
                cursor =
                        InlineSettings.MAGNIFY_GESTURE_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "magnify_navbar":
                cursor =
                        InlineSettings.MAGNIFY_NAVBAR_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "mobile_data":
                cursor =
                        InlineSettings.MOBILE_DATA_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "nfc":
                cursor = InlineSettings.NFC_SETTING.getUpdateCursor(context, sliceData, newValue);
                break;
            case "night_display":
                cursor =
                        InlineSettings.NIGHTDISPLAY_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "talkback":
                cursor =
                        InlineSettings.TALKBACK_SETTING.getUpdateCursor(
                                context, sliceData, newValue);
                break;
            case "master_wifi_toggle":
                cursor = InlineSettings.WIFI_SETTING.getUpdateCursor(context, sliceData, newValue);
                break;
            default:
                cursor = null;
                break;
        }
        if (cursor != null && cursor.moveToFirst()) {
            final int columnIndex = cursor.getColumnIndex(ExternalSettingsContract.NEW_VALUE);
            final int value = columnIndex >= 0 ? cursor.getInt(columnIndex) : UNKNOWN_VALUE;
            logUpdateSetting(context, callingPackage, key, value);
            return cursor;
        }
        throw new IllegalArgumentException("Invalid update special case key: ".concat(key));
    }

    private static void logAccessSetting(
            Context context, String callingPackage, String key, int value) {
        FeatureFactory.getFeatureFactory()
                .getMetricsFeatureProvider()
                .action(
                        SettingsEnums.PAGE_UNKNOWN,
                        SettingsEnums.ACTION_SETTINGS_PREFERENCE_CHANGE,
                        SettingsEnums.PAGE_UNKNOWN,
                        SharedPreferencesLogger.buildPrefKey(callingPackage + "/access", key),
                        value);
    }

    private static void logUpdateSetting(
            Context context, String callingPackage, String key, int value) {
        FeatureFactory.getFeatureFactory()
                .getMetricsFeatureProvider()
                .action(
                        SettingsEnums.PAGE_UNKNOWN,
                        SettingsEnums.ACTION_SETTINGS_PREFERENCE_CHANGE,
                        SettingsEnums.PAGE_UNKNOWN,
                        SharedPreferencesLogger.buildPrefKey(callingPackage, key),
                        value);
    }
}
