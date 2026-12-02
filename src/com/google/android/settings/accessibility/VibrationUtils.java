/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.VibrationAttributes;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;

import com.google.android.settings.R;
import com.google.common.collect.EvictingQueue;

import java.io.PrintWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Queue;

/** Backs the calls served by {@link VibrationContentProvider}. */
public abstract class VibrationUtils {
    private static final String TAG = "VibrationUtils";

    private static final String EXTRA_IS_AVAILABLE = "extra_is_available";
    private static final String EXTRA_IS_CHECKED = "extra_is_checked";
    private static final String EXTRA_RESULT = "extra_result";
    private static final String EXTRA_REQUESTED_TYPE = "extra_requested_type";
    private static final String EXTRA_VIBRATION_INTENSITY_VALUE = "extra_vibration_intensity_value";
    private static final String EXTRA_MAX_SUPPORTED_VIBRATION_INTENSITY =
            "extra_max_supported_vibration_intensity";
    private static final String EXTRA_MIN_SUPPORTED_VIBRATION_INTENSITY =
            "extra_min_supported_vibration_intensity";
    private static final String EXTRA_VIBRATION_INTENSITY_RESULT =
            "extra_vibration_intensity_result";
    private static final String EXTRA_PREVIEW_ATTRIBUTE = "extra_preview_attribute";

    private static final String ADAPTIVE_VIBRATION_SETTING_KEY = "adaptive_haptics_v2_enable";

    private static final int TYPE_RINGTONE = 1;
    private static final int TYPE_NOTIFICATION = 2;
    private static final int USAGE_INVALID = -1;

    private static final int MAX_HISTORY_SIZE = 20;

    private static final Queue<VibrationIntensityEvent> sEventHistory =
            EvictingQueue.create(MAX_HISTORY_SIZE);
    private static final DateTimeFormatter sDateFormat =
            DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS", Locale.US)
                    .withZone(ZoneId.systemDefault());

    static class VibrationIntensityEvent {
        final Instant mTimestamp = Instant.now();
        final int mCallingUid;
        final String mOperation;
        final int mVibrationType;
        final int mValue;
        final boolean mResult;

        VibrationIntensityEvent(
                int callingUid, String operation, int vibrationType, int value, boolean result) {
            mCallingUid = callingUid;
            mOperation = operation;
            mVibrationType = vibrationType;
            mValue = value;
            mResult = result;
        }

        private String toTypeString() {
            switch (mVibrationType) {
                case TYPE_RINGTONE:
                    return "RINGTONE";
                case TYPE_NOTIFICATION:
                    return "NOTIFICATION";
                default:
                    return String.valueOf(mVibrationType);
            }
        }
    }

    public static Bundle getAdaptiveVibrationAvailableBundle(Context context) {
        final Bundle bundle = new Bundle(1);
        bundle.putBoolean(EXTRA_IS_AVAILABLE, isAdaptiveVibrationAvailable(context));
        return bundle;
    }

    public static Bundle setAdaptiveVibrationChecked(Context context, Bundle extras) {
        if (extras == null) {
            Log.w(TAG, "The extra is null, no-op.");
            return null;
        }
        final boolean isChecked = extras.getBoolean(EXTRA_IS_CHECKED);
        final Bundle bundle = new Bundle(1);
        bundle.putBoolean(EXTRA_RESULT, updateAdaptiveVibrationSetting(context, isChecked));
        return bundle;
    }

    public static Bundle getVibrationIntensityBundle(
            Context context, Bundle extras, int maxSupportedIntensity) {
        if (extras == null) {
            Log.w(TAG, "The extra is null, no-op.");
            return null;
        }
        final Bundle bundle = new Bundle(1);
        final int type = extras.getInt(EXTRA_REQUESTED_TYPE);
        final String settingKey = getSettingKeyForType(type);
        if (settingKey == null) {
            return null;
        }
        final int defaultIntensity =
                context.getSystemService(Vibrator.class)
                        .getDefaultVibrationIntensity(getUsageForType(type));
        final int value = loadSystemSetting(context, settingKey, defaultIntensity);
        bundle.putInt(EXTRA_VIBRATION_INTENSITY_VALUE, value);
        bundle.putInt(EXTRA_MAX_SUPPORTED_VIBRATION_INTENSITY, maxSupportedIntensity);
        bundle.putInt(EXTRA_MIN_SUPPORTED_VIBRATION_INTENSITY, Vibrator.VIBRATION_INTENSITY_OFF);
        recordHistory("GET", type, value, true);
        return bundle;
    }

    public static Bundle setVibrationIntensityBundle(
            Context context, Bundle extras, int maxSupportedIntensity) {
        if (extras == null) {
            Log.w(TAG, "The extra is null, no-op.");
            return null;
        }
        final Bundle bundle = new Bundle(1);
        final int type = extras.getInt(EXTRA_REQUESTED_TYPE);
        final int value = extras.getInt(EXTRA_VIBRATION_INTENSITY_VALUE);
        if (value < Vibrator.VIBRATION_INTENSITY_OFF || value > maxSupportedIntensity) {
            Log.w(TAG, "Invalid value: " + value + " for type:" + type);
            return null;
        }
        final String settingKey = getSettingKeyForType(type);
        if (settingKey == null) {
            return null;
        }
        final boolean result = setSystemSetting(context, settingKey, value);
        bundle.putBoolean(EXTRA_VIBRATION_INTENSITY_RESULT, result);
        bundle.putParcelable(
                EXTRA_PREVIEW_ATTRIBUTE, createPreviewVibrationAttributes(getUsageForType(type)));
        recordHistory("SET", type, value, result);
        return bundle;
    }

    private static boolean isAdaptiveVibrationAvailable(Context context) {
        return context.getResources().getBoolean(R.bool.config_adaptive_alert_vibration_enabled);
    }

    private static boolean updateAdaptiveVibrationSetting(Context context, boolean isChecked) {
        Log.d(TAG, "updateAdaptiveVibrationSetting, checked:" + isChecked);
        return Settings.Secure.putInt(
                context.getContentResolver(), ADAPTIVE_VIBRATION_SETTING_KEY, isChecked ? 1 : 0);
    }

    private static int loadSystemSetting(Context context, String key, int defaultValue) {
        return Settings.System.getInt(context.getContentResolver(), key, defaultValue);
    }

    private static boolean setSystemSetting(Context context, String key, int value) {
        return Settings.System.putInt(context.getContentResolver(), key, value);
    }

    private static String getSettingKeyForType(int type) {
        switch (type) {
            case TYPE_RINGTONE:
                return Settings.System.RING_VIBRATION_INTENSITY;
            case TYPE_NOTIFICATION:
                return Settings.System.NOTIFICATION_VIBRATION_INTENSITY;
            default:
                Log.w(TAG, "Invalid settingKey for type: " + type);
                return null;
        }
    }

    private static int getUsageForType(int type) {
        switch (type) {
            case TYPE_RINGTONE:
                return VibrationAttributes.USAGE_RINGTONE;
            case TYPE_NOTIFICATION:
                return VibrationAttributes.USAGE_NOTIFICATION;
            default:
                Log.w(TAG, "Invalid usage for type: " + type);
                return USAGE_INVALID;
        }
    }

    private static void recordHistory(String operation, int type, int value, boolean result) {
        final int callingUid = Binder.getCallingUid();
        synchronized (sEventHistory) {
            sEventHistory.add(
                    new VibrationIntensityEvent(callingUid, operation, type, value, result));
        }
    }

    private static VibrationAttributes createPreviewVibrationAttributes(int usage) {
        return new VibrationAttributes.Builder()
                .setUsage(usage)
                .setFlags(
                        VibrationAttributes.FLAG_BYPASS_INTERRUPTION_POLICY
                                | VibrationAttributes.FLAG_INVALIDATE_SETTINGS_CACHE)
                .build();
    }

    public static void dumpHistory(PrintWriter pw, Context context) {
        pw.println("Recent Vibration Intensity History:");
        pw.println(
                String.format(
                        Locale.US,
                        "  %-23s | %-6s | %-30s | %-4s | %-12s | %-5s | %s",
                        "Timestamp",
                        "UID",
                        "Package",
                        "Op",
                        "Type",
                        "Val",
                        "Result"));
        final PackageManager packageManager = context.getPackageManager();
        synchronized (sEventHistory) {
            for (VibrationIntensityEvent event : sEventHistory) {
                final String packageName = packageManager.getNameForUid(event.mCallingUid);
                pw.println(
                        String.format(
                                Locale.US,
                                "  %-23s | %-6d | %-10s | %-4s | %-12s | %-5d | %s",
                                sDateFormat.format(event.mTimestamp),
                                event.mCallingUid,
                                packageName != null ? packageName : "N/A",
                                event.mOperation,
                                event.toTypeString(),
                                event.mValue,
                                event.mResult ? "OK" : "FAIL"));
            }
        }
        pw.println();
    }
}
