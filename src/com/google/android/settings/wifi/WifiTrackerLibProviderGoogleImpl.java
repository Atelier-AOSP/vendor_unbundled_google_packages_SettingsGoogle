/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.wifi;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.os.Handler;

import androidx.lifecycle.Lifecycle;

import com.android.settings.wifi.WifiTrackerLibProvider;
import com.android.wifitrackerlib.NetworkDetailsTracker;
import com.android.wifitrackerlib.NetworkRequestEntry;
import com.android.wifitrackerlib.PasspointWifiEntry;
import com.android.wifitrackerlib.StandardWifiEntry;
import com.android.wifitrackerlib.WifiPickerTracker;

import com.google.android.wifitrackerlib.GooglePasspointNetworkDetailsTracker;
import com.google.android.wifitrackerlib.GoogleStandardNetworkDetailsTracker;
import com.google.android.wifitrackerlib.GoogleWifiPickerTracker;

import java.time.Clock;

/** Creates the WifiTrackerLib trackers that add Wi-Fi sign-up (WSU) entries. */
public class WifiTrackerLibProviderGoogleImpl implements WifiTrackerLibProvider {

    @Override
    public WifiPickerTracker createWifiPickerTracker(
            Lifecycle lifecycle,
            Context context,
            Handler mainHandler,
            Handler workerHandler,
            Clock clock,
            long maxScanAgeMillis,
            long scanIntervalMillis,
            WifiPickerTracker.WifiPickerTrackerCallback listener) {
        return new GoogleWifiPickerTracker(
                lifecycle,
                context,
                context.getSystemService(WifiManager.class),
                context.getSystemService(ConnectivityManager.class),
                mainHandler,
                workerHandler,
                clock,
                maxScanAgeMillis,
                scanIntervalMillis,
                listener);
    }

    @Override
    public NetworkDetailsTracker createNetworkDetailsTracker(
            Lifecycle lifecycle,
            Context context,
            Handler mainHandler,
            Handler workerHandler,
            Clock clock,
            long maxScanAgeMillis,
            long scanIntervalMillis,
            String key) {
        if (key.startsWith(StandardWifiEntry.KEY_PREFIX)
                || key.startsWith(NetworkRequestEntry.KEY_PREFIX)) {
            return new GoogleStandardNetworkDetailsTracker(
                    lifecycle,
                    context,
                    context.getSystemService(WifiManager.class),
                    context.getSystemService(ConnectivityManager.class),
                    mainHandler,
                    workerHandler,
                    clock,
                    maxScanAgeMillis,
                    scanIntervalMillis,
                    key);
        }
        if (key.startsWith(PasspointWifiEntry.KEY_PREFIX)) {
            return new GooglePasspointNetworkDetailsTracker(
                    lifecycle,
                    context,
                    context.getSystemService(WifiManager.class),
                    context.getSystemService(ConnectivityManager.class),
                    mainHandler,
                    workerHandler,
                    clock,
                    maxScanAgeMillis,
                    scanIntervalMillis,
                    key);
        }
        return NetworkDetailsTracker.createNetworkDetailsTracker(
                lifecycle,
                context,
                context.getSystemService(WifiManager.class),
                context.getSystemService(ConnectivityManager.class),
                mainHandler,
                workerHandler,
                clock,
                maxScanAgeMillis,
                scanIntervalMillis,
                key);
    }
}
