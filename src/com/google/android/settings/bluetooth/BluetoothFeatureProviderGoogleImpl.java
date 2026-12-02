/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bluetooth;

import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.Spatializer;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;

import com.android.settings.bluetooth.BluetoothDetailsProfilesController;
import com.android.settings.bluetooth.BluetoothDiagnosisEntryPoint;
import com.android.settings.bluetooth.BluetoothFeatureProviderImpl;
import com.android.settings.bluetooth.Utils;
import com.android.settingslib.bluetooth.BluetoothUtils;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;

import com.google.android.settingslib.dcservice.DcServiceClientImpl;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class BluetoothFeatureProviderGoogleImpl extends BluetoothFeatureProviderImpl {
    private static final String TAG = "BtFeatureProvider";

    private static final String ACTION_CONNECTION_FAILURE_TIME_CHANGE =
            "com.android.settings.action.CONNECTION_FAILURE_TIME_CHANGE";
    private static final String PIXEL_SUPPORT_PACKAGE = "com.google.android.apps.pixel.support";
    private static final String EXTRA_ADDRESS = "address";
    private static final String EXTRA_TIMESTAMP = "timestamp";
    private static final String EXTRA_CONNECTION_FAILURE_TIME = "connection_failure_time";

    private final CavalryEntryPointProvider mCavalryProvider = new CavalryEntryPointProvider();

    @Override
    public List<ComponentName> getRelatedTools() {
        // Live Transcribe
        return List.of(
                new ComponentName(
                        "com.google.audio.hearing.visualization.accessibility.scribe",
                        "com.google.audio.hearing.visualization.accessibility.scribe"
                                + ".MainActivity"));
    }

    @Override
    public Spatializer getSpatializer(Context context) {
        return new SpatializerWrapper(
                context,
                new DcServiceClientImpl(context, Utils.getLocalBtManager(context)),
                super.getSpatializer(context));
    }

    @Override
    public List<Preference> getBluetoothExtraOptions(
            Context context, CachedBluetoothDevice device) {
        return ImmutableList.of();
    }

    @Override
    public Set<String> getInvisibleProfilePreferenceKeys(
            Context context, BluetoothDevice bluetoothDevice) {
        final ImmutableSet.Builder<String> builder = new ImmutableSet.Builder<>();
        builder.addAll(
                new DcServiceClientImpl(context, Utils.getLocalBtManager(context))
                        .getInvisibleBluetoothProfiles(bluetoothDevice));
        if (BluetoothUtils.isHeadset(bluetoothDevice)) {
            builder.add(BluetoothDetailsProfilesController.HIGH_QUALITY_AUDIO_PREF_TAG);
        }
        return builder.build();
    }

    @Override
    public void buildBluetoothDiagnosisAlertDialog(
            @NonNull Context context,
            @BluetoothDiagnosisEntryPoint int entryPoint,
            @Nullable CachedBluetoothDevice device,
            @NonNull Consumer<AlertDialog> onDialogBuilt) {
        switch (entryPoint) {
            case BluetoothDiagnosisEntryPoint.ENTRY_POINT_CAN_NOT_FIND:
                mCavalryProvider.buildCanNotFindDialog(context, onDialogBuilt);
                break;
            case BluetoothDiagnosisEntryPoint.ENTRY_POINT_CAN_NOT_PAIR:
                if (device == null) {
                    onDialogBuilt.accept(null);
                } else {
                    mCavalryProvider.buildCanNotPairDialog(context, device, onDialogBuilt);
                }
                break;
            case BluetoothDiagnosisEntryPoint.ENTRY_POINT_CAN_NOT_CONNECT:
                if (device == null) {
                    onDialogBuilt.accept(null);
                } else {
                    mCavalryProvider.buildCanNotConnectDialog(context, device, onDialogBuilt);
                }
                break;
            default:
                onDialogBuilt.accept(null);
        }
    }

    @Override
    public void notifyConnectionFailureTimeChange(
            @NonNull Context context, @NonNull CachedBluetoothDevice device, long timestamp) {
        final Intent intent = new Intent(ACTION_CONNECTION_FAILURE_TIME_CHANGE);
        intent.setPackage(PIXEL_SUPPORT_PACKAGE);
        intent.putExtra(EXTRA_ADDRESS, device.getAddress());
        intent.putExtra(EXTRA_TIMESTAMP, timestamp);
        intent.putExtra(EXTRA_CONNECTION_FAILURE_TIME, device.getConnectionFailureTimeMillis());
        context.sendBroadcast(intent);
        Log.d(
                TAG,
                "Broadcast connection failure time "
                        + device.getConnectionFailureTimeMillis()
                        + " for device "
                        + device.getAddress()
                        + " at "
                        + timestamp);
    }
}
