/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.survey;

import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;

import com.android.settings.bluetooth.Utils;
import com.android.settingslib.bluetooth.BluetoothUtils;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.hearingdevices.metrics.HearingDeviceStatsLogUtils;

import com.google.common.collect.ImmutableMap;

import java.util.ArrayList;
import java.util.stream.Collectors;

/** Product specific data providers for HaTS surveys, keyed by activity name. */
// Stock is abstract only because R8 found no instantiation.
public final class SurveyPsdProviders {

    private SurveyPsdProviders() {}

    /** Supplies the product specific data sent with a survey. */
    public interface Provider {
        ArrayList<Bundle> getPsd(Context context);
    }

    static ImmutableMap<String, Provider> createProvidersMap() {
        ImmutableMap.Builder<String, Provider> builder = ImmutableMap.builder();
        HearingDevicePsdProvider hearingDevicePsdProvider = new HearingDevicePsdProvider();
        for (String category : HearingDeviceStatsLogUtils.getHearingDeviceCategories()) {
            builder.put(category, hearingDevicePsdProvider);
        }
        return builder.build();
    }

    /** Sends the build and the bonded hearing devices with hearing device surveys. */
    public static class HearingDevicePsdProvider implements Provider {
        @Override
        public ArrayList<Bundle> getPsd(Context context) {
            ArrayList<Bundle> psd = new ArrayList<>();
            psd.add(createPsdBundle("android_build", Build.DISPLAY));
            LocalBluetoothManager localBtManager = Utils.getLocalBtManager(context);
            if (localBtManager != null) {
                String devices =
                        localBtManager.getCachedDeviceManager().getCachedDevicesCopy().stream()
                                .filter(device ->
                                        device.getBondState() == BluetoothDevice.BOND_BONDED
                                                && HearingDeviceStatsLogUtils
                                                        .isHearingOrHearableDevice(device))
                                .map(this::resolveBluetoothDeviceInfo)
                                .filter(info -> !TextUtils.isEmpty(info))
                                .distinct()
                                .collect(Collectors.joining(", "));
                if (!TextUtils.isEmpty(devices)) {
                    psd.add(createPsdBundle("bt_devices", devices));
                }
            }
            return psd;
        }

        private String resolveBluetoothDeviceInfo(CachedBluetoothDevice cachedDevice) {
            BluetoothDevice device = cachedDevice.getDevice();
            String manufacturer =
                    BluetoothUtils.getStringMetaData(
                            device, BluetoothDevice.METADATA_MANUFACTURER_NAME);
            String model =
                    BluetoothUtils.getStringMetaData(device, BluetoothDevice.METADATA_MODEL_NAME);
            if (TextUtils.isEmpty(manufacturer)) {
                return model;
            }
            return manufacturer + ":" + model;
        }
    }

    private static Bundle createPsdBundle(String key, String value) {
        Bundle bundle = new Bundle();
        bundle.putString("key", key);
        bundle.putString("value", value);
        return bundle;
    }
}
