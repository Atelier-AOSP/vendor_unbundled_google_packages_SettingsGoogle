/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification.syncacrossdevices;

import android.content.Context;

import com.android.settings.notification.syncacrossdevices.SyncAcrossDevicesFeatureCallback;
import com.android.settings.notification.syncacrossdevices.SyncAcrossDevicesFeatureProvider;

public class SyncAcrossDevicesFeatureProviderGoogleImpl
        implements SyncAcrossDevicesFeatureProvider {
    @Override
    public SyncAcrossDevicesFeatureUpdater getSyncAcrossDevicesFeatureUpdater(
            Context context, SyncAcrossDevicesFeatureCallback featurePreferenceCallback) {
        return new SyncAcrossDevicesFeatureUpdater(context, featurePreferenceCallback);
    }
}
