/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ProcessLifecycleOwner;
import androidx.preference.PreferenceScreen;

import com.android.settings.network.telephony.TelephonyTogglePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.utils.ThreadUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.Executors;

/** Base toggle controller for Connectivity Helper settings backed by ConnectivityMonitor. */
public abstract class ConnectivityHelperBasePreferenceController
        extends TelephonyTogglePreferenceController implements LifecycleObserver, OnStart {
    private final String mLogTag;
    private final boolean mDefaultValue;
    private final boolean mDeviceSupport;
    private ConnectivityHelperSettingsContract mConnectivityHelperSettingsContract;
    private boolean mIsCarrierAllowed;
    private boolean mIsChecked;
    private PreferenceScreen mScreen;

    public ConnectivityHelperBasePreferenceController(Context context, String key) {
        super(context, key);
        mLogTag = getLogTag();
        mDefaultValue = getDefaultValue();
        mIsChecked = mDefaultValue;
        mDeviceSupport = getDeviceSupport();
        mConnectivityHelperSettingsContract = getConnectivityHelperSettingsContract();
        Log.d(mLogTag, "isDeviceSupport: " + mDeviceSupport + "mIsChecked: " + mIsChecked);
    }

    @Override
    public int getAvailabilityStatus(int subId) {
        return mDeviceSupport && mIsCarrierAllowed ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void onStart() {
        Executors.newFixedThreadPool(1)
                .execute(() -> {
                    updateStateFromContentProvider();
                    ThreadUtils.postOnMainThread(this::refreshPreference);
                });
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        Log.d(mLogTag, "setChecked:" + isChecked);
        if (!mConnectivityHelperSettingsContract.setSettingsValue(isChecked)) {
            Log.d(mLogTag, "setChecked fails");
            return false;
        }
        return true;
    }

    @Override
    public boolean isChecked() {
        return mIsChecked;
    }

    public abstract String getKeyName();

    public abstract String getLogTag();

    public abstract boolean getDefaultValue();

    public abstract boolean getDeviceSupport();

    @VisibleForTesting
    ConnectivityHelperSettingsContract getConnectivityHelperSettingsContract() {
        return new ConnectivityHelperSettingsContract(mContext, getKeyName(), mDefaultValue);
    }

    @VisibleForTesting
    void updateStateFromContentProvider() {
        mConnectivityHelperSettingsContract.queryStateFromContentProvider();
        mIsCarrierAllowed = mConnectivityHelperSettingsContract.isFeatureEnabled();
        mIsChecked = mConnectivityHelperSettingsContract.getSettingsValue();
    }

    @VisibleForTesting
    void refreshPreference() {
        if (!ProcessLifecycleOwner.get()
                .getLifecycle()
                .getCurrentState()
                .isAtLeast(Lifecycle.State.STARTED)) {
            Log.d(
                    mLogTag,
                    "stop refresh. CurrentState:"
                            + ProcessLifecycleOwner.get().getLifecycle().getCurrentState().name());
            return;
        }
        if (mScreen != null) {
            displayPreference(mScreen);
        }
    }

    /** ContentProvider contract for reading and updating Connectivity Helper toggles. */
    public static class ConnectivityHelperSettingsContract {
        private static final String COLUMN_KEY = "KEY";
        private static final String COLUMN_VALUE = "VALUE";
        private static final String KEY_FEATURE_CONTROL = "feature_control";
        private static final String KEY_ON_DEVICE_NOTIFICATIONS = "on_device_notifications";
        private static final String KEY_D2D_NOTIFICATIONS = "d2d_notifications";
        private static final String VALUE_ON = "on";
        private static final String VALUE_OFF = "off";

        private final Uri mSettingsUri =
                Uri.parse(
                        "content://com.google.android.connectivitymonitor.connectivityhelperprovider/settings");
        private final Context mContext;
        private final String mUiKey;
        private final String mLog;
        private ArrayList<String> mSettingsKeys =
                new ArrayList<>(
                        Arrays.asList(
                                KEY_FEATURE_CONTROL,
                                KEY_ON_DEVICE_NOTIFICATIONS,
                                KEY_D2D_NOTIFICATIONS));
        private boolean mIsFeatureEnabled;
        private boolean mIsFeatureState;

        ConnectivityHelperSettingsContract(Context context, String uiKey, boolean defaultValue) {
            mContext = context;
            mUiKey = uiKey;
            mIsFeatureState = defaultValue;
            mLog = "ch_" + uiKey;
        }

        public boolean setSettingsValue(boolean enabled) {
            if (!isValidKey(mUiKey)) {
                Log.d(mLog, "the column name is wrong");
                return false;
            }
            ContentValues values = new ContentValues();
            values.put(mUiKey, enabled ? VALUE_ON : VALUE_OFF);
            try {
                if (mContext.getContentResolver().update(mSettingsUri, values, null, null) > 0) {
                    return true;
                }
            } catch (IllegalArgumentException e) {
                Log.d(mLog, "setSettingsValue get exception: " + e);
            }
            return false;
        }

        public boolean getSettingsValue() {
            if (!isValidKey(mUiKey)) {
                Log.d(mLog, "the key is wrong");
                return false;
            }
            return mIsFeatureState;
        }

        public boolean isFeatureEnabled() {
            return mIsFeatureEnabled;
        }

        public void queryStateFromContentProvider() {
            Log.d(mLog, "query the state from ContentProvider");
            Cursor cursor =
                    mContext.getContentResolver().query(mSettingsUri, null, null, null, null);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    if (cursor.getColumnNames() != null) {
                        String key = cursor.getString(cursor.getColumnIndex(COLUMN_KEY));
                        String value = cursor.getString(cursor.getColumnIndex(COLUMN_VALUE));
                        if (TextUtils.isEmpty(key) || TextUtils.isEmpty(value)) {
                            continue;
                        }
                        if (key.equals(KEY_FEATURE_CONTROL)) {
                            mIsFeatureEnabled = value.equals(VALUE_ON);
                            Log.d(mLog, "isFeatureEnabled: the state:" + mIsFeatureEnabled);
                        } else if (key.equals(mUiKey)) {
                            mIsFeatureState = value.equals(VALUE_ON);
                            Log.d(mLog, "getSettingsValue: the state:" + mIsFeatureState);
                        }
                    }
                }
                cursor.close();
            }
        }

        private boolean isValidKey(String key) {
            return mSettingsKeys.contains(key);
        }
    }
}
