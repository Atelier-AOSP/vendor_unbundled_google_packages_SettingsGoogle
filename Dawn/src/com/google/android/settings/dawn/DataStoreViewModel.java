/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.json.JSONException;
import org.json.JSONObject;

public class DataStoreViewModel extends AndroidViewModel {
    private static final String TAG = "DataStoreViewModel";
    private static final String ACTION_GET_DATASTORE = "getDatastore";
    private static final String ACTION_SET_DATASTORE = "setDatastore";
    private static final String KEY_DATASTORE_KEY = "dataStoreKey";
    private static final String KEY_DATASTORE_VALUE = "dataStoreValue";
    private static final String KEY_DATASTORE_RESULT = "dataStoreResult";
    static final String KEY_TRANSIT_SETTINGS_LAUNCHED = "transit_settings_launched";
    static final String KEY_RINGER_MODE_INDEX = "ringer_mode_index";
    static final String KEY_BLUETOOTH = "bluetooth";
    private static final int RESPONSE_CODE_OK = 200;
    private static final int ERROR_CODE_UNKNOWN = -999;
    private static final int ERROR_CODE_JSON = -5;
    private static final int ERROR_CODE_NO_REQUESTER = -6;

    private final MutableLiveData<String> mBluetoothStatus;
    private final MutableLiveData<String> mRingerModeIndex;
    private MainServiceRequester mServiceRequester;
    private final MutableLiveData<String> mTransitSettingsLaunched;

    public DataStoreViewModel(Application application) {
        super(application);
        mTransitSettingsLaunched = new MutableLiveData<>();
        mBluetoothStatus = new MutableLiveData<>();
        mRingerModeIndex = new MutableLiveData<>();
    }

    public LiveData<String> getTransitSettingsLaunched() {
        return mTransitSettingsLaunched;
    }

    public LiveData<String> getBluetoothStatus() {
        return mBluetoothStatus;
    }

    public LiveData<String> getRingerModeIndex() {
        return mRingerModeIndex;
    }

    public void init(MainServiceRequester serviceRequester) {
        mServiceRequester = serviceRequester;
        getStringValue(KEY_TRANSIT_SETTINGS_LAUNCHED);
        getStringValue(KEY_RINGER_MODE_INDEX);
        getStringValue(KEY_BLUETOOTH);
    }

    public void handleServiceData(String dataJson) {
        Log.d(TAG, "handleServiceData, dataJson: " + dataJson);
        try {
            JSONObject json = new JSONObject(dataJson);
            String action = json.optString("ACTION", "UNKNOWN_ACTION_RECEIVED");
            int responseCode =
                    Integer.parseInt(
                            json.optString("RESPONSE_CODE", Integer.toString(ERROR_CODE_UNKNOWN)));
            String data = json.optString("DATA", null);
            if (responseCode != RESPONSE_CODE_OK) {
                Log.w(TAG, "Operation failed. Code: " + responseCode + ", Data: " + data);
                return;
            }
            if (data == null) {
                Log.e(TAG, "Successful response has null data.");
                return;
            }
            JSONObject result = new JSONObject(data);
            switch (action) {
                case ACTION_GET_DATASTORE:
                    handleGetResult(result);
                    break;
                case ACTION_SET_DATASTORE:
                    Log.d(
                            TAG,
                            "SET Success: Key="
                                    + result.optString(KEY_DATASTORE_KEY)
                                    + ", Success="
                                    + "true".equals(result.optString(KEY_DATASTORE_RESULT)));
                    break;
                default:
                    break;
            }
        } catch (NumberFormatException e) {
            Log.e(TAG, "Failed to parse response code: " + e.getMessage());
        } catch (JSONException e) {
            Log.e(TAG, "Failed to parse service callback JSON: " + e.getMessage());
        }
    }

    private void handleGetResult(JSONObject result) {
        String key = result.optString(KEY_DATASTORE_KEY);
        String value =
                result.isNull(KEY_DATASTORE_VALUE) ? null : result.optString(KEY_DATASTORE_VALUE);
        if ("null".equals(value)) {
            value = null;
        }
        Log.d(TAG, "GET Success: Key=" + key + ", Value=" + value);
        switch (key) {
            case KEY_TRANSIT_SETTINGS_LAUNCHED:
                mTransitSettingsLaunched.postValue(value);
                break;
            case KEY_BLUETOOTH:
                mBluetoothStatus.postValue(value);
                break;
            case KEY_RINGER_MODE_INDEX:
                mRingerModeIndex.postValue(value);
                break;
            default:
                Log.w(TAG, "Received GET for unknown key: " + key);
                break;
        }
    }

    public void handleServiceError(String action, String errorCode, String errorMessage) {
        Log.e(
                TAG,
                "handleServiceError: Action="
                        + action
                        + ", Code="
                        + parseErrorCode(errorCode)
                        + ", Msg="
                        + errorMessage);
    }

    private int parseErrorCode(String errorCode) {
        try {
            return Integer.parseInt(errorCode);
        } catch (NumberFormatException e) {
            Log.e(TAG, "Received an invalid errorCode format: " + errorCode);
            return ERROR_CODE_UNKNOWN;
        }
    }

    public void getStringValue(String key) {
        if (mServiceRequester == null) {
            handleServiceError(
                    ACTION_GET_DATASTORE,
                    Integer.toString(ERROR_CODE_NO_REQUESTER),
                    "Service requester not initialized.");
            return;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("ACTION", ACTION_GET_DATASTORE);
            json.put(KEY_DATASTORE_KEY, key);
        } catch (JSONException e) {
            handleServiceError(
                    ACTION_GET_DATASTORE,
                    Integer.toString(ERROR_CODE_JSON),
                    "Failed to build GET request JSON.");
            return;
        }
        mServiceRequester.sendServiceRequest(ACTION_GET_DATASTORE, json.toString());
    }

    public void setStringValue(String key, String value) {
        switch (key) {
            case KEY_BLUETOOTH -> mBluetoothStatus.postValue(value);
            case KEY_RINGER_MODE_INDEX -> mRingerModeIndex.postValue(value);
            case KEY_TRANSIT_SETTINGS_LAUNCHED -> mTransitSettingsLaunched.postValue(value);
            default -> Log.w(TAG, "setStringValue called with an unknown key: " + key);
        }
        if (mServiceRequester == null) {
            handleServiceError(
                    ACTION_SET_DATASTORE,
                    Integer.toString(ERROR_CODE_NO_REQUESTER),
                    "Service requester not initialized.");
            return;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("ACTION", ACTION_SET_DATASTORE);
            json.put(KEY_DATASTORE_KEY, key);
            json.put(KEY_DATASTORE_VALUE, value);
        } catch (JSONException e) {
            handleServiceError(
                    ACTION_SET_DATASTORE,
                    Integer.toString(ERROR_CODE_JSON),
                    "Failed to build SET request JSON.");
            return;
        }
        mServiceRequester.sendServiceRequest(ACTION_SET_DATASTORE, json.toString());
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        mServiceRequester = null;
    }
}
