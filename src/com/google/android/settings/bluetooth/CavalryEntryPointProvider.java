/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bluetooth;

import android.app.settings.SettingsEnums;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.android.settings.bluetooth.BluetoothDeviceDetailsFragment;
import com.android.settings.core.SubSettingLauncher;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;

import com.google.android.apps.pixel.support.featureavailabilityservice.proto.FeatureAvailabilityRequest;
import com.google.android.apps.pixel.support.featureavailabilityservice.proto.FeatureAvailabilityResponse;
import com.google.android.apps.pixel.support.featureavailabilityservice.proto.FeatureAvailabilityResponse.FeatureAvailability;
import com.google.android.apps.pixel.support.featureavailabilityservice.proto.FeatureAvailabilityServiceGrpc;
import com.google.android.apps.pixel.support.featureavailabilityservice.proto.FeatureType;
import com.google.android.settings.R;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import io.grpc.ManagedChannel;
import io.grpc.binder.AndroidComponentAddress;
import io.grpc.binder.BinderChannelBuilder;
import io.grpc.binder.UntrustedSecurityPolicies;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Builds the Bluetooth diagnosis dialogs that point to Pixel Troubleshooting ("Cavalry"), when it
 * reports the matching troubleshooter as available.
 */
public class CavalryEntryPointProvider {
    private static final String TAG = "CavalryEntryProvider";

    private static final AndroidComponentAddress CAVALRY_DIRECT_ADDRESS =
            AndroidComponentAddress.forRemoteComponent(
                    "com.google.android.apps.pixel.support",
                    "com.google.android.apps.pixel.support.featureavailabilityservice"
                            + ".FeatureAvailabilityEndpointService");
    private static final long CHANNEL_SHUTDOWN_TIMEOUT_SECONDS = 5;
    private static final String KEY_DEVICE_ADDRESS = "device_address";

    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    /** Builds the dialog for a device that can't be found. */
    public void buildCanNotFindDialog(Context context, Consumer<AlertDialog> onDialogBuilt) {
        Futures.addCallback(
                checkCavalryFeatureAvailability(
                        FeatureAvailabilityRequest.newBuilder()
                                .addFeatureType(FeatureType.FEATURE_TYPE_BLUETOOTH_CANNOT_FIND)
                                .build(),
                        context),
                new FutureCallback<FeatureAvailabilityResponse>() {
                    @Override
                    public void onSuccess(FeatureAvailabilityResponse response) {
                        final String title =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_find_alert_dialog_title);
                        final String message =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_find_alert_dialog_message);
                        final int positiveButtonResId =
                                R.string.bluetooth_diagnosis_alert_dialog_run_test;
                        final Intent intent =
                                getTroubleshooterIntent(
                                        response, FeatureType.FEATURE_TYPE_BLUETOOTH_CANNOT_FIND);
                        if (intent == null) {
                            onDialogBuilt.accept(null);
                            return;
                        }
                        context.getMainExecutor()
                                .execute(() -> {
                                    final AlertDialog dialog =
                                            getBasicAlertDialog(context, title, message)
                                                    .setPositiveButton(
                                                            positiveButtonResId,
                                                            (d, which) -> {
                                                                d.dismiss();
                                                                context.startActivity(intent);
                                                            })
                                                    .create();
                                    Log.d(TAG, "Built can-not-find dialog");
                                    onDialogBuilt.accept(dialog);
                                });
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        onDialogBuilt.accept(null);
                        Log.e(TAG, "gRPC call with Cavalry for can-not-find entry point failed", t);
                    }
                },
                mExecutor);
    }

    /** Builds the dialog for a device that can't be paired. */
    public void buildCanNotPairDialog(
            Context context, CachedBluetoothDevice device, Consumer<AlertDialog> onDialogBuilt) {
        Futures.addCallback(
                checkCavalryFeatureAvailability(
                        FeatureAvailabilityRequest.newBuilder()
                                .addFeatureType(FeatureType.FEATURE_TYPE_BLUETOOTH_CANNOT_PAIR)
                                .build(),
                        context),
                new FutureCallback<FeatureAvailabilityResponse>() {
                    @Override
                    public void onSuccess(FeatureAvailabilityResponse response) {
                        final String title =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_pair_alert_dialog_title,
                                        device.getName());
                        final String message =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_pair_alert_dialog_message);
                        final int positiveButtonResId =
                                R.string.bluetooth_diagnosis_alert_dialog_run_test;
                        final Intent intent =
                                getTroubleshooterIntent(
                                        response, FeatureType.FEATURE_TYPE_BLUETOOTH_CANNOT_PAIR);
                        if (intent == null
                                || intent.resolveActivity(context.getPackageManager()) == null) {
                            onDialogBuilt.accept(null);
                            return;
                        }
                        final DialogInterface.OnClickListener onClickListener =
                                (d, which) -> {
                                    d.dismiss();
                                    try {
                                        context.startActivity(intent);
                                    } catch (ActivityNotFoundException e) {
                                        Log.e(TAG, "Failed to start Cavalry", e);
                                    }
                                };
                        context.getMainExecutor()
                                .execute(() -> {
                                    final AlertDialog dialog =
                                            getBasicAlertDialog(context, title, message)
                                                    .setPositiveButton(
                                                            positiveButtonResId, onClickListener)
                                                    .create();
                                    Log.d(
                                            TAG,
                                            "Built can-not-pair dialog for "
                                                    + getAnonymizedAddress(device));
                                    onDialogBuilt.accept(dialog);
                                });
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        onDialogBuilt.accept(null);
                        Log.e(TAG, "gRPC call with Cavalry for can-not-pair entry point failed", t);
                    }
                },
                mExecutor);
    }

    /** Builds the dialog for a device that can't connect; it opens the device details. */
    public void buildCanNotConnectDialog(
            Context context, CachedBluetoothDevice device, Consumer<AlertDialog> onDialogBuilt) {
        Futures.addCallback(
                checkCavalryFeatureAvailability(
                        FeatureAvailabilityRequest.newBuilder()
                                .addFeatureType(FeatureType.FEATURE_TYPE_BLUETOOTH_CANNOT_CONNECT)
                                .build(),
                        context),
                new FutureCallback<FeatureAvailabilityResponse>() {
                    @Override
                    public void onSuccess(FeatureAvailabilityResponse response) {
                        final String title =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_connect_alert_dialog_title,
                                        device.getName());
                        final String message =
                                context.getString(
                                        R.string
                                                .bluetooth_diagnosis_can_not_connect_alert_dialog_message,
                                        device.getName());
                        final int positiveButtonResId =
                                R.string.bluetooth_diagnosis_alert_dialog_device_settings;
                        final Bundle args = new Bundle();
                        args.putString(KEY_DEVICE_ADDRESS, device.getDevice().getAddress());
                        final SubSettingLauncher launcher =
                                new SubSettingLauncher(context)
                                        .setDestination(
                                                BluetoothDeviceDetailsFragment.class.getName())
                                        .setArguments(args)
                                        .setTitleRes(
                                                com.android.settings.R.string.device_details_title)
                                        .setSourceMetricsCategory(SettingsEnums.PAGE_UNKNOWN);
                        final boolean available =
                                response.getFeatureAvailabilityList().stream()
                                        .filter(availability ->
                                                availability
                                                        .getFeatureType()
                                                        .equals(
                                                                FeatureType
                                                                        .FEATURE_TYPE_BLUETOOTH_CANNOT_CONNECT))
                                        .findAny()
                                        .map(FeatureAvailability::getIsAvailable)
                                        .orElse(false);
                        if (!available) {
                            onDialogBuilt.accept(null);
                            return;
                        }
                        context.getMainExecutor()
                                .execute(() -> {
                                    final AlertDialog dialog =
                                            getBasicAlertDialog(context, title, message)
                                                    .setPositiveButton(
                                                            positiveButtonResId,
                                                            (d, which) -> {
                                                                launcher.launch();
                                                                d.dismiss();
                                                            })
                                                    .create();
                                    Log.d(
                                            TAG,
                                            "Built can-not-connect dialog for "
                                                    + getAnonymizedAddress(device));
                                    onDialogBuilt.accept(dialog);
                                });
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        onDialogBuilt.accept(null);
                        Log.e(
                                TAG,
                                "gRPC call with Cavalry for can-not-connect entry point failed",
                                t);
                    }
                },
                mExecutor);
    }

    private static String getAnonymizedAddress(CachedBluetoothDevice device) {
        return device.getDevice() != null ? device.getDevice().getAnonymizedAddress() : null;
    }

    private static Intent getTroubleshooterIntent(
            FeatureAvailabilityResponse response, FeatureType featureType) {
        return response.getFeatureAvailabilityList().stream()
                .filter(availability ->
                        availability.getFeatureType().equals(featureType)
                                && availability.getIsAvailable())
                .findAny()
                .map(availability -> new Intent(availability.getIntentAction()))
                .orElse(null);
    }

    private ListenableFuture<FeatureAvailabilityResponse> checkCavalryFeatureAvailability(
            FeatureAvailabilityRequest request, Context context) {
        final ManagedChannel channel =
                BinderChannelBuilder.forAddress(CAVALRY_DIRECT_ADDRESS, context)
                        .securityPolicy(UntrustedSecurityPolicies.untrustedPublic())
                        .build();
        final ListenableFuture<FeatureAvailabilityResponse> future =
                FeatureAvailabilityServiceGrpc.newFutureStub(channel)
                        .checkFeatureAvailability(request);
        Futures.addCallback(
                future,
                new FutureCallback<FeatureAvailabilityResponse>() {
                    @Override
                    public void onSuccess(FeatureAvailabilityResponse response) {
                        shutdownChannel(channel);
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        shutdownChannel(channel);
                    }
                },
                mExecutor);
        return future;
    }

    private static void shutdownChannel(ManagedChannel channel) {
        try {
            channel.shutdownNow()
                    .awaitTermination(CHANNEL_SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.w(TAG, "Channel shutdown interrupted.");
            Thread.currentThread().interrupt();
        }
    }

    private AlertDialog.Builder getBasicAlertDialog(Context context, String title, String message) {
        final AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setMessage(message);
        builder.setNegativeButton(
                R.string.bluetooth_diagnosis_alert_dialog_cancel,
                (dialog, which) -> dialog.dismiss());
        return builder;
    }
}
