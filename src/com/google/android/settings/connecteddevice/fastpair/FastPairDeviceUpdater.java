/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.connecteddevice.fastpair;

import android.app.settings.SettingsEnums;
import android.bluetooth.BluetoothDevice;
import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.ArrayMap;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.android.settings.bluetooth.Utils;
import com.android.settings.connecteddevice.DevicePreferenceCallback;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.widget.GearPreference;
import com.android.settingslib.bluetooth.BluetoothCallback;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.utils.ThreadUtils;
import com.android.settingslib.widget.AdaptiveOutlineDrawable;

import com.google.android.settings.R;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lists the unpaired Fast Pair devices saved to the user's account, as provided by Settings
 * Intelligence, and pairs them on tap.
 */
public class FastPairDeviceUpdater
        implements com.android.settings.connecteddevice.fastpair.FastPairDeviceUpdater,
                BluetoothCallback {
    private static final String TAG = "FastPairDeviceUpdater";
    private static final boolean DEBUG = Log.isLoggable(TAG, Log.DEBUG);

    private static final Uri PROXY_AUTHORITY =
            new Uri.Builder()
                    .scheme(ContentResolver.SCHEME_CONTENT)
                    .authority("com.google.android.settings.intelligence.provider.fastpair")
                    .build();
    private static final String METHOD_GET_UNPAIRED_FAST_PAIR_ITEMS =
            "method_get_unpaired_fast_pair_items";
    private static final String METHOD_TRIGGER_FAST_PAIR_BY_ACCOUNT_KEY =
            "method_trigger_fast_pair_by_account_key";
    private static final String EXTRA_FAST_PAIR_ITEMS = "extra_fast_pair_items";
    private static final String EXTRA_TITLE = "extra_title";
    private static final String EXTRA_ICON = "extra_icon";
    private static final String EXTRA_TIMESTAMP = "extra_timestamp";
    private static final String EXTRA_ACCOUNT_KEY = "extra_account_key";
    private static final String EXTRA_DEVICE_TYPE = "extra_device_type";
    private static final String EXTRA_PAIR_RESULT = "extra_pair_result";

    private static final int PAIR_RESULT_DEVICE_NOT_FOUND = 0;
    private static final int PAIR_RESULT_SUCCEED = 1;
    private static final int PAIR_RESULT_ERROR = 2;

    // Fast Pair device type for true wireless headphones; no public constant. ???
    private static final int DEVICE_TYPE_TRUE_WIRELESS_HEADPHONES = 7;

    private final Context mContext;
    private final DevicePreferenceCallback mDevicePreferenceCallback;
    private final MetricsFeatureProvider mMetricsFeatureProvider =
            FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    private ContentResolver mContentResolver;
    private LocalBluetoothManager mLocalBluetoothManager;
    private Context mPreferenceContext = null;
    private ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    final Map<FastPairItem, GearPreference> mPreferenceMap = new ArrayMap<>();

    public FastPairDeviceUpdater(
            Context context, DevicePreferenceCallback devicePreferenceCallback) {
        mContext = context;
        mDevicePreferenceCallback = devicePreferenceCallback;
        mContentResolver = context.getContentResolver();
        mLocalBluetoothManager = Utils.getLocalBtManager(context);
    }

    @Override
    public void registerCallback() {
        if (mLocalBluetoothManager == null) {
            Log.w(TAG, "registerCallback() Bluetooth is not supported on this device");
            return;
        }
        mLocalBluetoothManager.getEventManager().registerCallback(this);
    }

    @Override
    public void unregisterCallback() {
        if (mLocalBluetoothManager == null) {
            Log.w(TAG, "unregisterCallback() Bluetooth is not supported on this device");
            return;
        }
        mLocalBluetoothManager.getEventManager().unregisterCallback(this);
    }

    @Override
    public void forceUpdate() {
        if (mLocalBluetoothManager == null) {
            Log.w(TAG, "forceUpdate() Bluetooth is not supported on this device");
            return;
        }
        fetchFastPairDevice();
    }

    @Override
    public void setPreferenceContext(Context preferenceContext) {
        mPreferenceContext = preferenceContext;
    }

    @Override
    public void onDeviceBondStateChanged(
            @NonNull CachedBluetoothDevice cachedDevice, int bondState) {
        if (DEBUG) {
            Log.d(TAG, "onDeviceBondStateChanged, bondState = " + bondState);
        }
        if (bondState == BluetoothDevice.BOND_BONDED) {
            forceUpdate();
        }
    }

    private void fetchFastPairDevice() {
        if (DEBUG) {
            Log.d(TAG, "Trigger fetch Fast Pair devices.");
        }
        Futures.addCallback(
                Futures.submit(
                        () -> {
                            try (ContentProviderClient client =
                                    mContentResolver.acquireUnstableContentProviderClient(
                                            PROXY_AUTHORITY)) {
                                return client.call(METHOD_GET_UNPAIRED_FAST_PAIR_ITEMS, null, null);
                            }
                        },
                        mExecutor),
                new FutureCallback<Bundle>() {
                    @Override
                    public void onSuccess(Bundle result) {
                        if (result == null) {
                            Log.w(TAG, METHOD_GET_UNPAIRED_FAST_PAIR_ITEMS + "returns null");
                            return;
                        }
                        final List<FastPairItem> items =
                                result
                                        .<Bundle>getParcelableArrayList(EXTRA_FAST_PAIR_ITEMS)
                                        .stream()
                                        .map(FastPairDeviceUpdater.this::convertToFastPairItem)
                                        .filter(item -> item.getAccountKey() != null)
                                        .toList();
                        mMetricsFeatureProvider.action(
                                mContext,
                                SettingsEnums.ACTION_SETTINGS_PREVIOUSLY_USED_WITH_ACCOUNT_LIST,
                                items.size());
                        final Iterator<Map.Entry<FastPairItem, GearPreference>> iterator =
                                mPreferenceMap.entrySet().iterator();
                        while (iterator.hasNext()) {
                            final Map.Entry<FastPairItem, GearPreference> entry = iterator.next();
                            if (!items.contains(entry.getKey())) {
                                mDevicePreferenceCallback.onDeviceRemoved(entry.getValue());
                                iterator.remove();
                            }
                        }
                        for (FastPairItem item : items) {
                            if (mPreferenceMap.keySet().contains(item)) {
                                continue;
                            }
                            if (mPreferenceContext == null) {
                                Log.w(TAG, "Skip build preference due to context is null");
                                continue;
                            }
                            final GearPreference preference = buildPreference(item);
                            mPreferenceMap.put(item, preference);
                            mDevicePreferenceCallback.onDeviceAdded(preference);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        Log.w(
                                TAG,
                                String.format(
                                        "%s call fails due to %s",
                                        METHOD_GET_UNPAIRED_FAST_PAIR_ITEMS, t.getMessage()));
                    }
                },
                mExecutor);
    }

    private GearPreference buildPreference(FastPairItem item) {
        Objects.requireNonNull(mPreferenceContext);
        final GearPreference preference = new GearPreference(mPreferenceContext, null);
        preference.setTitle(item.getTitle());
        if (item.getIcon() != null) {
            final int iconSize =
                    mContext.getResources()
                            .getDimensionPixelSize(
                                    com.android.settingslib.R.dimen.bt_nearby_icon_size);
            preference.setIcon(
                    new AdaptiveOutlineDrawable(
                            mContext.getResources(),
                            Bitmap.createScaledBitmap(item.getIcon(), iconSize, iconSize, false)));
        }
        preference.setOrder(convertTimestampToOrder(item.getLastObservationTimestampMillis()));
        preference.setOnPreferenceClickListener(pref -> {
            updatePreferenceAttr(preference, false);
            triggerFastPair(preference, item);
            return true;
        });
        return preference;
    }

    private void triggerFastPair(GearPreference preference, FastPairItem item) {
        mMetricsFeatureProvider.action(
                mContext,
                SettingsEnums.ACTION_SETTINGS_PREVIOUSLY_USED_WITH_ACCOUNT_BLUETOOTH_PAIR);
        Futures.addCallback(
                Futures.submit(
                        () -> {
                            final Bundle extras = new Bundle();
                            extras.putByteArray(EXTRA_ACCOUNT_KEY, item.getAccountKey());
                            try (ContentProviderClient client =
                                    mContentResolver.acquireUnstableContentProviderClient(
                                            PROXY_AUTHORITY)) {
                                return client.call(
                                        METHOD_TRIGGER_FAST_PAIR_BY_ACCOUNT_KEY, null, extras);
                            }
                        },
                        mExecutor),
                new FutureCallback<Bundle>() {
                    @Override
                    public void onSuccess(Bundle result) {
                        if (result == null) {
                            Log.w(TAG, METHOD_TRIGGER_FAST_PAIR_BY_ACCOUNT_KEY + "returns null");
                            updatePreferenceAttr(preference, true);
                            return;
                        }
                        final int pairResult = result.getInt(EXTRA_PAIR_RESULT);
                        if (DEBUG) {
                            Log.d(
                                    TAG,
                                    METHOD_TRIGGER_FAST_PAIR_BY_ACCOUNT_KEY
                                            + "returns "
                                            + pairResult);
                        }
                        updatePreferenceAttr(preference, true);
                        handlePairResult(pairResult, item);
                    }

                    @Override
                    public void onFailure(@NonNull Throwable t) {
                        updatePreferenceAttr(preference, true);
                        Log.w(
                                TAG,
                                String.format(
                                        "%s call fails due to %s",
                                        METHOD_TRIGGER_FAST_PAIR_BY_ACCOUNT_KEY, t.getMessage()));
                    }
                },
                mExecutor);
    }

    private void handlePairResult(int pairResult, FastPairItem item) {
        switch (pairResult) {
            case PAIR_RESULT_SUCCEED:
                mMetricsFeatureProvider.action(
                        mContext,
                        SettingsEnums.ACTION_SETTINGS_PREVIOUSLY_USED_WITH_ACCOUNT_PAIR_SUCCEED);
                forceUpdate();
                break;
            case PAIR_RESULT_ERROR:
                mMetricsFeatureProvider.action(
                        mContext,
                        SettingsEnums
                                .ACTION_SETTINGS_PREVIOUSLY_USED_WITH_ACCOUNT_BLUETOOTH_PAIR_ERROR);
                forceUpdate();
                break;
            case PAIR_RESULT_DEVICE_NOT_FOUND:
                mMetricsFeatureProvider.action(
                        mContext,
                        SettingsEnums
                                .ACTION_SETTINGS_PREVIOUSLY_USED_WITH_ACCOUNT_BLUETOOTH_PAIR_NOT_FOUND);
                showDeviceNotFoundDialog(item.getDeviceType());
                break;
            default:
                break;
        }
    }

    private void showDeviceNotFoundDialog(int deviceType) {
        ThreadUtils.postOnMainThread(() -> {
            if (mPreferenceContext == null) {
                Log.w(TAG, "Skip device not found dialog due to context is null");
                return;
            }
            new AlertDialog.Builder(mPreferenceContext)
                    .setTitle(
                            mPreferenceContext.getString(
                                    R.string.fast_pair_device_not_found_dialog_title))
                    .setNegativeButton(com.android.settingslib.R.string.done, null)
                    .setMessage(
                            deviceType == DEVICE_TYPE_TRUE_WIRELESS_HEADPHONES
                                    ? R.string.fast_pair_device_not_found_tws_headphone_description
                                    : R.string.fast_pair_device_not_found_other_device_description)
                    .create()
                    .show();
        });
    }

    private void updatePreferenceAttr(GearPreference preference, boolean enabled) {
        ThreadUtils.postOnMainThread(() -> {
            preference.setSummary(
                    enabled
                            ? com.android.settingslib.R.string.summary_empty
                            : com.android.settingslib.R.string.bluetooth_connecting);
            preference.setEnabled(enabled);
        });
    }

    private int convertTimestampToOrder(long timestampMillis) {
        // Most recently observed first.
        return (int) (-timestampMillis / 1000);
    }

    private FastPairItem convertToFastPairItem(Bundle bundle) {
        final FastPairItem.Builder builder = FastPairItem.builder();
        builder.setTitle(bundle.getString(EXTRA_TITLE));
        builder.setIcon(bundle.getParcelable(EXTRA_ICON));
        builder.setLastObservationTimestampMillis(bundle.getLong(EXTRA_TIMESTAMP, 0L));
        if (bundle.getByteArray(EXTRA_ACCOUNT_KEY) != null) {
            builder.setAccountKey(bundle.getByteArray(EXTRA_ACCOUNT_KEY));
        }
        builder.setDeviceType(bundle.getInt(EXTRA_DEVICE_TYPE, 0));
        return builder.build();
    }
}
