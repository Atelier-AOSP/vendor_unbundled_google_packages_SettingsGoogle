/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.powermonitor;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.os.BatteryUsageStats;
import android.os.ConditionVariable;
import android.os.PowerManager;
import android.os.PowerMonitor;
import android.os.PowerMonitorReadings;
import android.os.UserHandle;
import android.os.health.SystemHealthManager;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.fuelgauge.BatteryUtils;
import com.android.settings.fuelgauge.batteryusage.BatteryEntry;
import com.android.settings.fuelgauge.batteryusage.ConvertUtils;
import com.android.settings.fuelgauge.batteryusage.DataProcessor;
import com.android.settingslib.fuelgauge.BatteryStatus;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Dumps battery, power rail and battery consumer metrics to a file for power tooling. Disabled by
 * default and enabled through {@code BatteryBroadcastReceiver} on userdebug builds.
 */
public final class PowerMonitorBroadcastReceiver extends BroadcastReceiver {
    private static final String TAG = "PowerMonitorBroadcastReceiver";
    private static final String ACTION_DUMP_POWER_CONSUMPTION_DATA =
            "com.google.android.settings.action.DUMP_POWER_CONSUMPTION_DATA";
    private static final String EXTRA_IS_START = "isStart";
    private static final String METRICS_FILE_NAME = "ujeta_power_metrics.txt";

    @VisibleForTesting static Supplier<List<BatteryEntry>> sFakeBatteryEntryListSupplier;

    /** Enables this receiver, which the manifest declares disabled. */
    public static void enable(Context context) {
        Log.d(TAG, "Enable power monitor broadcast receiver.");
        context.getPackageManager()
                .setComponentEnabledSetting(
                        new ComponentName(context, PowerMonitorBroadcastReceiver.class),
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_DUMP_POWER_CONSUMPTION_DATA.equals(intent.getAction())) {
            return;
        }
        Log.d(TAG, "onReceive:" + intent.getAction());
        enqueueDumpWork(context.getApplicationContext(), intent);
    }

    @VisibleForTesting
    static PowerMonitorMetrics dumpPowerMonitorMetrics(Context context) {
        long startTime = System.currentTimeMillis();
        PowerManager powerManager = context.getSystemService(PowerManager.class);
        DeviceBatteryState deviceBatteryState = getDeviceBatteryState(context, powerManager);
        List<PowerRail> powerRails = getPowerRailList(context);
        List<BatteryConsumer> batteryConsumers = getBatteryConsumerList(context);
        int thermalStatus = powerManager.getCurrentThermalStatus();
        long dataLoadDuration = System.currentTimeMillis() - startTime;
        Log.d(TAG, String.format("dumpPowerMonitorMetrics() in %d/ms", dataLoadDuration));
        return constructPowerMonitorMetrics(
                deviceBatteryState,
                powerRails,
                batteryConsumers,
                startTime,
                dataLoadDuration,
                thermalStatus);
    }

    private static void enqueueDumpWork(Context context, Intent intent) {
        Thread thread =
                new Thread(() ->
                        saveMetricsToFile(
                                context,
                                dumpPowerMonitorMetrics(context),
                                intent.getBooleanExtra(EXTRA_IS_START, false)));
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    private static DeviceBatteryState getDeviceBatteryState(
            Context context, PowerManager powerManager) {
        int coulombCounter = getCoulombCounter(context);
        Intent batteryIntent = BatteryUtils.getBatteryIntent(context);
        int batteryLevel = BatteryStatus.getBatteryLevel(batteryIntent);
        int batteryStatus =
                batteryIntent.getIntExtra(
                        BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN);
        int batteryHealth =
                batteryIntent.getIntExtra(
                        BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
        return DeviceBatteryState.newBuilder()
                .setCoulombCounter(coulombCounter)
                .setBatteryLevel(batteryLevel)
                .setBatteryStatus(batteryStatus)
                .setBatteryHealth(batteryHealth)
                .setIsBatterySaverEnabled(powerManager.isPowerSaveMode())
                .build();
    }

    private static List<PowerRail> getPowerRailList(Context context) {
        SystemHealthManager systemHealthManager =
                context.getSystemService(SystemHealthManager.class);
        List<PowerRail> powerRails = new ArrayList<>();
        // Nothing writes this in stock either; the rethrow below is kept as stock has it.
        final RuntimeException[] exception = new RuntimeException[1];
        ConditionVariable conditionVariable = new ConditionVariable();
        systemHealthManager.getSupportedPowerMonitors(
                /* executor= */ null,
                powerMonitors -> {
                    if (powerMonitors.isEmpty()) {
                        conditionVariable.open();
                        return;
                    }
                    systemHealthManager.getPowerMonitorReadings(
                            powerMonitors,
                            /* executor= */ null,
                            readings -> {
                                powerRails.addAll(
                                        convertPowerMonitorListToProto(powerMonitors, readings));
                                conditionVariable.open();
                            });
                });
        conditionVariable.block();
        if (exception[0] != null) {
            throw exception[0];
        }
        return powerRails.isEmpty() ? null : powerRails;
    }

    private static List<BatteryConsumer> getBatteryConsumerList(Context context) {
        try (BatteryUsageStats batteryUsageStats =
                DataProcessor.getBatteryUsageStats(context, /* isFromPeriodJob= */ true)) {
            List<BatteryEntry> batteryEntries =
                    sFakeBatteryEntryListSupplier != null
                            ? sFakeBatteryEntryListSupplier.get()
                            : DataProcessor.generateBatteryEntryListFromBatteryUsageStats(
                                    context, batteryUsageStats);
            return convertBatteryEntryListToProto(batteryEntries);
        } catch (IOException e) {
            Log.e(TAG, "getBatteryConsumerList:", e);
            return null;
        }
    }

    private static PowerMonitorMetrics constructPowerMonitorMetrics(
            DeviceBatteryState deviceBatteryState,
            List<PowerRail> powerRails,
            List<BatteryConsumer> batteryConsumers,
            long timestamp,
            long dataLoadDuration,
            int thermalStatus) {
        PowerMonitorMetrics.Builder builder =
                PowerMonitorMetrics.newBuilder()
                        .setTimestampMs(timestamp)
                        .setDeviceBatteryState(deviceBatteryState)
                        .setDataLoadDurationMs(dataLoadDuration)
                        .setThermalStatus(thermalStatus);
        if (powerRails != null && !powerRails.isEmpty()) {
            builder.addAllPowerRails(powerRails);
        }
        if (batteryConsumers != null && !batteryConsumers.isEmpty()) {
            builder.addAllBatteryConsumers(batteryConsumers);
        }
        return builder.build();
    }

    private static int getCoulombCounter(Context context) {
        return context.getSystemService(BatteryManager.class)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
    }

    private static List<PowerRail> convertPowerMonitorListToProto(
            List<PowerMonitor> powerMonitors, PowerMonitorReadings readings) {
        if (readings == null) {
            return null;
        }
        return powerMonitors.stream()
                .map(powerMonitor -> convertPowerMonitorToProto(powerMonitor, readings))
                .collect(Collectors.toList());
    }

    private static PowerRail convertPowerMonitorToProto(
            PowerMonitor powerMonitor, PowerMonitorReadings readings) {
        return PowerRail.newBuilder()
                .setName(powerMonitor.getName())
                .setType(powerMonitor.getType())
                .setEnergyUws(readings.getConsumedEnergy(powerMonitor))
                .setTimestampMs(readings.getTimestampMillis(powerMonitor))
                .build();
    }

    private static List<BatteryConsumer> convertBatteryEntryListToProto(
            List<BatteryEntry> batteryEntries) {
        if (batteryEntries == null || batteryEntries.size() == 0) {
            return null;
        }
        return batteryEntries.stream()
                .filter(entry ->
                        entry.getConsumedPower() != 0
                                || entry.getTimeInForegroundMs() != 0
                                || entry.getTimeInBackgroundMs() != 0)
                .map(PowerMonitorBroadcastReceiver::convertBatteryEntryToProto)
                .collect(Collectors.toList());
    }

    private static BatteryConsumer convertBatteryEntryToProto(BatteryEntry entry) {
        return BatteryConsumer.newBuilder()
                .setUid(entry.getUid())
                .setUserId(UserHandle.getUserId(entry.getUid()))
                .setAppLabel(entry.getLabel() != null ? entry.getLabel() : "")
                .setPackageName(
                        entry.getDefaultPackageName() != null ? entry.getDefaultPackageName() : "")
                .setPowerComponentId(entry.getPowerComponentId())
                .setConsumerType(convertToBatteryConsumerType(entry.getConsumerType()))
                .setConsumedPower(entry.getConsumedPower())
                .setConsumedPowerForeground(entry.getConsumedPowerInForeground())
                .setConsumedPowerForegroundService(entry.getConsumedPowerInForegroundService())
                .setConsumedPowerBackground(entry.getConsumedPowerInBackground())
                .setConsumedPowerCached(entry.getConsumedPowerInCached())
                .setUsageTimeForegroundMs(entry.getTimeInForegroundMs())
                .setUsageTimeBackgroundMs(entry.getTimeInBackgroundMs())
                .build();
    }

    private static BatteryConsumerType convertToBatteryConsumerType(int consumerType) {
        switch (consumerType) {
            case ConvertUtils.CONSUMER_TYPE_SYSTEM_BATTERY:
                return BatteryConsumerType.BATTERY_CONSUMER_TYPE_SYSTEM;
            case ConvertUtils.CONSUMER_TYPE_UID_BATTERY:
                return BatteryConsumerType.BATTERY_CONSUMER_TYPE_APP;
            default:
                return BatteryConsumerType.BATTERY_CONSUMER_TYPE_UNKNOWN;
        }
    }

    private static void saveMetricsToFile(
            Context context, PowerMonitorMetrics metrics, boolean isStart) {
        try {
            String metricsString = Base64.encodeToString(metrics.toByteArray(), Base64.DEFAULT);
            String path = context.getFilesDir() + "/" + METRICS_FILE_NAME;
            File file = new File(path);
            if (isStart && file.exists()) {
                file.delete();
            }
            file.createNewFile();
            String snapshot = "START_OF_SNAPSHOT\n" + metricsString + "END_OF_SNAPSHOT\n";
            try (FileOutputStream outputStream = new FileOutputStream(file, /* append= */ true)) {
                outputStream.write(snapshot.getBytes(StandardCharsets.UTF_8));
                Log.d(TAG, "saveMetricsToFile() succeeded in " + path);
            }
        } catch (IOException e) {
            Log.w(TAG, "saveMetricsToFile() failed: ", e);
        }
    }
}
