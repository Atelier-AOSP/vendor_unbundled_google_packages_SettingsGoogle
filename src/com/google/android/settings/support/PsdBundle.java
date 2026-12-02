/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.support;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.BatteryStatsManager;
import android.os.BatteryUsageStats;
import android.os.UidBatteryConsumer;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.bluetooth.Utils;
import com.android.settings.fuelgauge.BatteryUtils;
import com.android.settings.fuelgauge.batterytip.AppInfo;
import com.android.settings.fuelgauge.batterytip.BatteryTipPolicy;
import com.android.settings.fuelgauge.batterytip.BatteryTipUtils;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.HeadsetProfile;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Product specific data (PSD) key/value pairs attached to help and feedback requests. */
public class PsdBundle {
    private static final String TAG = "PsdBundle";
    private static final String KEY_COLUMN = "KEY";
    private static final String VALUE_COLUMN = "VALUE";
    private static final String[] TELEPHONY_PROJECTION = {KEY_COLUMN, VALUE_COLUMN};

    private final String[] mKeys;
    private final String[] mValues;

    private PsdBundle(Builder builder) {
        mKeys = builder.mSignalKeys.toArray(new String[builder.mSignalKeys.size()]);
        mValues = builder.mSignalValues.toArray(new String[builder.mSignalValues.size()]);
    }

    public String[] getKeys() {
        return mKeys;
    }

    public String[] getValues() {
        return mValues;
    }

    /** Builder for {@link PsdBundle}; values beyond the size limit are sent empty. */
    public static class Builder {
        private static final String TELEPHONY_AUTHORITY =
                "com.google.android.connectivitymonitor.troubleshooterprovider";
        private static final String CALL_STATISTICS_PATH = "call_statistics";
        private static final String DIAGNOSTICS_PATH = "diagnostics";

        private final Context mContext;
        private final long mPsdValuesSizeLimit;
        private final BatteryUtils mBatteryUtils;
        private final List<String> mSignalKeys = new ArrayList<>();
        private final List<String> mSignalValues = new ArrayList<>();
        private long mPsdValuesSize = 0;
        private BatteryUsageStats mBatteryUsageStats;

        public Builder(Context context, long psdValuesSizeLimit) {
            this(context, psdValuesSizeLimit, BatteryUtils.getInstance(context));
        }

        @VisibleForTesting
        Builder(Context context, long psdValuesSizeLimit, BatteryUtils batteryUtils) {
            mContext = context;
            mPsdValuesSizeLimit = psdValuesSizeLimit;
            mBatteryUtils = batteryUtils;
        }

        public PsdBundle build() {
            return new PsdBundle(this);
        }

        public Builder addSignal(String key, String value) {
            mSignalKeys.add(key);
            if (value != null && mPsdValuesSize + value.length() <= mPsdValuesSizeLimit) {
                mSignalValues.add(value);
                mPsdValuesSize += value.length();
            } else {
                mSignalValues.add("");
            }
            return this;
        }

        /** Adds the apps that used at least one percent of the battery since the last charge. */
        public Builder addTopBatteryApps() {
            BatteryUsageStats batteryUsageStats = getBatteryUsageStats();
            int dischargePercentage = batteryUsageStats.getDischargePercentage();
            double totalPower = batteryUsageStats.getConsumedPower();
            double onePercentPower = totalPower / dischargePercentage;
            List<UidBatteryConsumer> consumers = batteryUsageStats.getUidBatteryConsumers();
            consumers.sort((a, b) -> Double.compare(b.getConsumedPower(), a.getConsumedPower()));
            StringBuilder names = new StringBuilder();
            StringBuilder percentages = new StringBuilder();
            for (UidBatteryConsumer consumer : consumers) {
                if (consumer.getConsumedPower() < onePercentPower
                        || mBatteryUtils.shouldHideUidBatteryConsumer(consumer)) {
                    continue;
                }
                String packageName = mBatteryUtils.getPackageName(consumer.getUid());
                percentages.append(
                        (int)
                                mBatteryUtils.calculateBatteryPercent(
                                        consumer.getConsumedPower(),
                                        totalPower,
                                        dischargePercentage));
                percentages.append(',');
                names.append(packageName);
                names.append(',');
            }
            if (names.length() > 0) {
                names.setLength(names.length() - 1);
                percentages.setLength(percentages.length() - 1);
            }
            addSignal("noe_battery_usage_names", names.toString());
            addSignal("noe_battery_usage_percentages", percentages.toString());
            try {
                batteryUsageStats.close();
            } catch (Exception e) {
                Log.e(TAG, "BatteryUsageStats.close() failed", e);
            }
            return this;
        }

        public Builder addBatteryAnomalyApps() {
            StringBuilder names = new StringBuilder();
            StringBuilder types = new StringBuilder();
            for (AppInfo appInfo : getAnomalyAppList()) {
                for (Integer anomalyType : appInfo.anomalyTypes) {
                    names.append(appInfo.packageName);
                    names.append(',');
                    types.append(anomalyType);
                    types.append(',');
                }
            }
            if (names.length() != 0) {
                names.setLength(names.length() - 1);
                types.setLength(types.length() - 1);
            }
            addSignal("noe_battery_anomaly_names", names.toString());
            addSignal("noe_battery_anomaly_types", types.toString());
            return this;
        }

        public Builder addConnectedBluetoothDevicesSignals() {
            StringBuilder names = new StringBuilder();
            StringBuilder headsetEnabled = new StringBuilder();
            StringBuilder a2dpEnabled = new StringBuilder();
            LocalBluetoothManager localBtManager = getLocalBtManager(mContext);
            for (BluetoothDevice device : getBondedBtDevices(mContext)) {
                if (device.isConnected()) {
                    processBTDevice(localBtManager, names, headsetEnabled, a2dpEnabled, device);
                }
            }
            for (StringBuilder builder : new StringBuilder[] {names, headsetEnabled, a2dpEnabled}) {
                if (builder.length() > 0) {
                    builder.deleteCharAt(builder.length() - 1);
                }
            }
            addSignal("noe_connected_bluetooth_devices", names.toString());
            addSignal("noe_connected_bluetooth_devices_headset", headsetEnabled.toString());
            addSignal("noe_connected_bluetooth_devices_a2dp", a2dpEnabled.toString());
            return this;
        }

        public Builder addPairedBluetoothDevices() {
            StringBuilder names = new StringBuilder();
            for (BluetoothDevice device : getBondedBtDevices(mContext)) {
                names.append(getEncodedName(device.getAlias()));
                names.append(',');
            }
            if (names.length() > 0) {
                names.deleteCharAt(names.length() - 1);
            }
            addSignal("noe_paired_bluetooth_devices", names.toString());
            return this;
        }

        public Builder addTelephonyTroubleshooterStatisticsSignals() {
            addSignal("noe_telephony_stats_signal_flag", "");
            return addTelephonyCursorSignals(CALL_STATISTICS_PATH);
        }

        public Builder addTelephonyTroubleshooterDiagnosticSignals() {
            addSignal("noe_telephony_diagnostic_signal_flag", "");
            return addTelephonyCursorSignals(DIAGNOSTICS_PATH);
        }

        @VisibleForTesting
        List<AppInfo> getAnomalyAppList() {
            return BatteryTipUtils.detectAnomalies(
                    mContext,
                    System.currentTimeMillis()
                            - TimeUnit.HOURS.toMillis(
                                    new BatteryTipPolicy(mContext).appRestrictionActiveHour));
        }

        private Builder addTelephonyCursorSignals(String path) {
            Uri uri =
                    new Uri.Builder()
                            .scheme("content")
                            .authority(TELEPHONY_AUTHORITY)
                            .path(path)
                            .build();
            try (Cursor cursor =
                    mContext.getContentResolver()
                            .query(uri, TELEPHONY_PROJECTION, null, null, null)) {
                if (cursor == null) {
                    return this;
                }
                String[] columnNames = cursor.getColumnNames();
                if (columnNames == null || columnNames.length == 0 || !cursor.moveToFirst()) {
                    return this;
                }
                int keyIndex = cursor.getColumnIndex(KEY_COLUMN);
                int valueIndex = cursor.getColumnIndex(VALUE_COLUMN);
                if (valueIndex == -1 || keyIndex == -1) {
                    return this;
                }
                do {
                    addSignal(cursor.getString(keyIndex), cursor.getString(valueIndex));
                } while (cursor.moveToNext());
            }
            return this;
        }

        private BatteryUsageStats getBatteryUsageStats() {
            if (mBatteryUsageStats == null) {
                mBatteryUsageStats =
                        mContext.getSystemService(BatteryStatsManager.class).getBatteryUsageStats();
            }
            return mBatteryUsageStats;
        }

        private void processBTDevice(
                LocalBluetoothManager localBtManager,
                StringBuilder names,
                StringBuilder headsetEnabled,
                StringBuilder a2dpEnabled,
                BluetoothDevice device) {
            boolean isHeadsetEnabled = false;
            boolean isA2dpEnabled = false;
            if (localBtManager != null) {
                for (LocalBluetoothProfile profile :
                        localBtManager
                                .getCachedDeviceManager()
                                .findDevice(device)
                                .getUiAccessibleProfiles()) {
                    if (profile instanceof HeadsetProfile && profile.isEnabled(device)) {
                        isHeadsetEnabled = true;
                    }
                    if (profile instanceof A2dpProfile && profile.isEnabled(device)) {
                        isA2dpEnabled = true;
                    }
                }
            }
            names.append(getEncodedName(device.getAlias()));
            names.append(',');
            headsetEnabled.append(isHeadsetEnabled);
            headsetEnabled.append(',');
            a2dpEnabled.append(isA2dpEnabled);
            a2dpEnabled.append(',');
        }

        private String getEncodedName(String name) {
            return Uri.encode(name);
        }

        private LocalBluetoothManager getLocalBtManager(Context context) {
            return Utils.getLocalBtManager(context);
        }

        private Set<BluetoothDevice> getBondedBtDevices(Context context) {
            BluetoothManager bluetoothManager = context.getSystemService(BluetoothManager.class);
            if (bluetoothManager == null) {
                return null;
            }
            BluetoothAdapter adapter = bluetoothManager.getAdapter();
            return adapter != null ? adapter.getBondedDevices() : null;
        }
    }
}
