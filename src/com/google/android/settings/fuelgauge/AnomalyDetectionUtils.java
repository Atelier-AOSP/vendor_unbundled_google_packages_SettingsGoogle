/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.app.admin.DevicePolicyManager;
import android.content.ContentResolver;
import android.content.Context;
import android.hardware.display.BrightnessInfo;
import android.os.BatteryStatsManager;
import android.os.Bundle;
import android.os.UserManager;
import android.os.WakeLockStats;
import android.provider.Settings;
import android.util.ArrayMap;
import android.util.Log;
import android.view.Display;

import com.android.settings.fuelgauge.batteryusage.DetectRequestSourceType;
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyEventList;
import com.android.settingslib.display.BrightnessUtils;

/** Asks Turbo to detect battery anomalies from the current settings and wake lock stats. */
public abstract class AnomalyDetectionUtils {
    private static final String TAG = "AnomalyDetectionUtils";
    private static final String AUTHORITY =
            "com.google.android.apps.turbo.anomaly_detection_provider";

    static final String KEY_ADAPTIVE_BRIGHTNESS = "adaptive_brightness_settings";
    static final String KEY_APP_WAKELOCK_STATS = "app_wakelock_stats";
    static final String KEY_BRIGHTNESS = "brightness_settings";
    static final String KEY_DETECT_REQUEST_SOURCE_TYPE = "detect_request_source_type";
    static final String KEY_DISPLAY_DRAIN_RATE = "display_drain_rate";
    static final String KEY_SCREEN_TIMEOUT = "screen_timeout_settings";
    static final String KEY_TIMESTAMP = "system_timestamp";
    static final String METHOD_DETECT_SETTINGS_STATE = "detect_settings_state";

    public static PowerAnomalyEventList detectPowerAnomaly(
            Context context,
            double displayDrain,
            DetectRequestSourceType detectRequestSourceType,
            boolean isAppWakeLockDataCollectionEnabled) {
        ContentResolver contentResolver = context.getContentResolver();
        try {
            Bundle bundle = new Bundle();
            long timestamp = System.currentTimeMillis();
            collectSettingsDataToBundle(
                    context, bundle, timestamp, displayDrain, detectRequestSourceType);
            if (isAppWakeLockDataCollectionEnabled) {
                collectWakeLockDataToBundle(context, bundle, timestamp, detectRequestSourceType);
            }
            Bundle result =
                    contentResolver.call(
                            AUTHORITY, METHOD_DETECT_SETTINGS_STATE, /* arg= */ null, bundle);
            if (result.isEmpty()) {
                return PowerAnomalyEventList.getDefaultInstance();
            }
            return PowerAnomalyEventList.parseFrom(
                    result.getByteArray(METHOD_DETECT_SETTINGS_STATE));
        } catch (Exception e) {
            Log.e(TAG, "Failed in detecting settings anomaly: " + AUTHORITY, e);
            return null;
        }
    }

    static void collectSettingsDataToBundle(
            Context context,
            Bundle bundle,
            long timestamp,
            double displayDrain,
            DetectRequestSourceType detectRequestSourceType) {
        collectSettingsData(context, timestamp, displayDrain, detectRequestSourceType)
                .forEach(bundle::putObject);
    }

    static void collectWakeLockDataToBundle(
            Context context,
            Bundle bundle,
            long timestamp,
            DetectRequestSourceType detectRequestSourceType) {
        if (detectRequestSourceType != DetectRequestSourceType.TYPE_DATA_LOADER) {
            return;
        }
        WakeLockStats wakeLockStats = getWakeLockStats(context);
        if (wakeLockStats == null) {
            return;
        }
        AppWakeLockStats appWakeLockStats =
                convertWakeLockStatsToAppWakeLockStats(wakeLockStats, timestamp);
        bundle.putByteArray(KEY_APP_WAKELOCK_STATS, appWakeLockStats.toByteArray());
        Log.d(
                TAG,
                String.format(
                        "collectWakeLockDataToBundle wakelocks.size = %d,"
                                + " aggregatedWakelocks.size = %d",
                        appWakeLockStats.getWakelocksCount(),
                        appWakeLockStats.getAggregatedWakelocksCount()));
    }

    private static ArrayMap<String, Object> collectSettingsData(
            Context context,
            long timestamp,
            double displayDrain,
            DetectRequestSourceType detectRequestSourceType) {
        Bundle userRestrictions = getUserRestrictions(context);
        ContentResolver contentResolver = context.getContentResolver();
        ArrayMap<String, Object> data = new ArrayMap<>(5);
        data.put(KEY_TIMESTAMP, timestamp);
        data.put(KEY_DISPLAY_DRAIN_RATE, displayDrain);
        data.put(KEY_ADAPTIVE_BRIGHTNESS, getAdaptiveBrightness(contentResolver, userRestrictions));
        data.put(KEY_BRIGHTNESS, getBrightness(context, userRestrictions));
        data.put(KEY_SCREEN_TIMEOUT, getScreenTimeout(contentResolver, userRestrictions));
        data.put(KEY_DETECT_REQUEST_SOURCE_TYPE, detectRequestSourceType.getNumber());
        return data;
    }

    private static long getScreenTimeout(ContentResolver contentResolver, Bundle restrictions) {
        if (restrictions.getBoolean(UserManager.DISALLOW_CONFIG_SCREEN_TIMEOUT, false)) {
            return -1L;
        }
        return Settings.System.getLong(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, -1L);
    }

    private static boolean getAdaptiveBrightness(
            ContentResolver contentResolver, Bundle restrictions) {
        return restrictions.getBoolean(UserManager.DISALLOW_CONFIG_BRIGHTNESS, false)
                || Settings.System.getInt(
                                contentResolver,
                                Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                        == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
    }

    private static double getBrightness(Context context, Bundle restrictions) {
        if (restrictions.getBoolean(UserManager.DISALLOW_CONFIG_BRIGHTNESS, false)) {
            return 0;
        }
        Display display = context.getDisplay();
        if (display == null) {
            return getPercentage(BrightnessUtils.GAMMA_SPACE_MIN);
        }
        BrightnessInfo info = display.getBrightnessInfo();
        int gamma =
                info != null
                        ? BrightnessUtils.convertLinearToGammaFloat(
                                info.brightness, info.brightnessMinimum, info.brightnessMaximum)
                        : BrightnessUtils.GAMMA_SPACE_MIN;
        return getPercentage(gamma);
    }

    private static double getPercentage(double value) {
        if (value > BrightnessUtils.GAMMA_SPACE_MAX) {
            return 1.0;
        }
        if (value < BrightnessUtils.GAMMA_SPACE_MIN) {
            return 0.0;
        }
        return (value - BrightnessUtils.GAMMA_SPACE_MIN)
                / (BrightnessUtils.GAMMA_SPACE_MAX - BrightnessUtils.GAMMA_SPACE_MIN);
    }

    private static Bundle getUserRestrictions(Context context) {
        UserManager userManager = context.getSystemService(UserManager.class);
        DevicePolicyManager devicePolicyManager =
                context.getSystemService(DevicePolicyManager.class);
        if (!devicePolicyManager.isDeviceManaged() || userManager.isManagedProfile()) {
            return Bundle.EMPTY;
        }
        return userManager.getUserRestrictions();
    }

    private static WakeLockStats getWakeLockStats(Context context) {
        BatteryStatsManager batteryStatsManager =
                context.getSystemService(BatteryStatsManager.class);
        return batteryStatsManager != null ? batteryStatsManager.getWakeLockStats() : null;
    }

    private static AppWakeLockStats convertWakeLockStatsToAppWakeLockStats(
            WakeLockStats wakeLockStats, long timestamp) {
        AppWakeLockStats.Builder builder = AppWakeLockStats.newBuilder();
        for (WakeLockStats.WakeLock wakeLock : wakeLockStats.getWakeLocks()) {
            builder.addWakelocks(convertWakeLockToAppWakeLock(wakeLock, timestamp));
        }
        for (WakeLockStats.WakeLock wakeLock : wakeLockStats.getAggregatedWakeLocks()) {
            builder.addAggregatedWakelocks(convertWakeLockToAppWakeLock(wakeLock, timestamp));
        }
        return builder.build();
    }

    private static AppWakeLock convertWakeLockToAppWakeLock(
            WakeLockStats.WakeLock wakeLock, long timestamp) {
        return AppWakeLock.newBuilder()
                .setTimestampMs(timestamp)
                .setUid(wakeLock.uid)
                .setName(wakeLock.name)
                .setIsAggregated(wakeLock.isAggregated)
                .setTotalCount(wakeLock.totalWakeLockData.timesAcquired)
                .setTotalDurationMs(wakeLock.totalWakeLockData.totalTimeHeldMs)
                .setTotalHoldingDurationMs(wakeLock.totalWakeLockData.timeHeldMs)
                .setBackgroundCount(wakeLock.backgroundWakeLockData.timesAcquired)
                .setBackgroundDurationMs(wakeLock.backgroundWakeLockData.totalTimeHeldMs)
                .setBackgroundHoldingDurationMs(wakeLock.backgroundWakeLockData.timeHeldMs)
                .build();
    }
}
