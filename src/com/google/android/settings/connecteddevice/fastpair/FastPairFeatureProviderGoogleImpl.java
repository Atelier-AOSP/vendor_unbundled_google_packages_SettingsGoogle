/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.connecteddevice.fastpair;

import android.content.Context;

import com.android.settings.connecteddevice.DevicePreferenceCallback;
import com.android.settings.connecteddevice.fastpair.FastPairFeatureProvider;

public class FastPairFeatureProviderGoogleImpl implements FastPairFeatureProvider {

    @Override
    public FastPairDeviceUpdater getFastPairDeviceUpdater(
            Context context, DevicePreferenceCallback devicePreferenceCallback) {
        return new FastPairDeviceUpdater(context, devicePreferenceCallback);
    }
}
