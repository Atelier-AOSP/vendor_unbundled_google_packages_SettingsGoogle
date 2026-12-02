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

public class LocationHistoryViewModel extends AndroidViewModel {
    private static final String TAG = "LocationHistoryViewModel";
    private static final String KEY_ACTION = "ACTION";
    private static final String KEY_RESPONSE_CODE = "RESPONSE_CODE";
    private static final String KEY_DATA = "DATA";
    private static final String KEY_ACCOUNT_INDEX = "ACCOUNT_INDEX";
    private static final String KEY_STATUS = "status";
    private static final String ACTION_GET_LH_ELIGIBILITY = "GET_LH_ELIGIBILITY";
    private static final String ACTION_RECORD_CONSENT_IMPRESSION = "RECORD_CONSENT_IMPRESSION";
    private static final String UNKNOWN_ACTION = "UNKNOWN_ACTION_RECEIVED";
    private static final int RESPONSE_CODE_OK = 200;
    private static final int RESPONSE_CODE_UNKNOWN = -999;
    private static final int RESPONSE_CODE_INVALID_DATA = -3;

    private final MutableLiveData<Boolean> mIsInitialPermissionsEnabled;
    private final MutableLiveData<String> mLocationHistoryStatus;
    private MainServiceRequester mServiceRequester;

    public LocationHistoryViewModel(Application application) {
        super(application);
        mLocationHistoryStatus = new MutableLiveData<>();
        mIsInitialPermissionsEnabled = new MutableLiveData<>();
    }

    public LiveData<String> getLocationHistoryStatus() {
        return mLocationHistoryStatus;
    }

    public LiveData<Boolean> getIsInitialPermissionsEnabled() {
        return mIsInitialPermissionsEnabled;
    }

    public void init(MainServiceRequester serviceRequester) {
        mServiceRequester = serviceRequester;
    }

    public void handleServiceData(String dataJson) {
        Log.d(TAG, "handleServiceData, dataJson: " + dataJson);
        try {
            JSONObject json = new JSONObject(dataJson);
            String action = json.optString(KEY_ACTION, UNKNOWN_ACTION);
            int responseCode = json.optInt(KEY_RESPONSE_CODE, RESPONSE_CODE_UNKNOWN);
            String data = json.optString(KEY_DATA, null);
            String responseData = null;
            if (responseCode != RESPONSE_CODE_OK) {
                responseData = data;
            } else if (action.equals(ACTION_GET_LH_ELIGIBILITY)
                    || action.equals(ACTION_RECORD_CONSENT_IMPRESSION)) {
                if (data == null) {
                    responseData = "Successful response has no data.";
                    responseCode = RESPONSE_CODE_INVALID_DATA;
                } else {
                    try {
                        responseData = new JSONObject(data).optString(KEY_STATUS, null);
                    } catch (JSONException e) {
                        Log.e(
                                TAG,
                                "Failed to parse successful eligibility response JSON: "
                                        + e.getMessage());
                        responseData = "Failed to parse successful response data.";
                        responseCode = RESPONSE_CODE_INVALID_DATA;
                    }
                }
            }
            if (responseCode == RESPONSE_CODE_OK) {
                if (action.equals(ACTION_GET_LH_ELIGIBILITY)) {
                    mLocationHistoryStatus.postValue(responseData);
                }
                Log.d(TAG, "Operation success: " + action);
            } else {
                Log.e(
                        TAG,
                        "The operation failed. responseCode: "
                                + responseCode
                                + ", responseData: "
                                + responseData);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Unable to parse the dataJson: " + e.getMessage());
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
            Log.e(TAG, "Received an invalid errorCode format： " + errorCode);
            return RESPONSE_CODE_UNKNOWN;
        }
    }

    public void requestLocationHistoryStatus(int accountIndex) {
        sendAccountRequest(ACTION_GET_LH_ELIGIBILITY, accountIndex);
    }

    public void recordConsentImpression(int accountIndex) {
        sendAccountRequest(ACTION_RECORD_CONSENT_IMPRESSION, accountIndex);
    }

    private void sendAccountRequest(String action, int accountIndex) {
        if (mServiceRequester == null) {
            Log.e(TAG, "Service requester is not initialized (" + action + ").");
            return;
        }
        JSONObject json = new JSONObject();
        try {
            json.put(KEY_ACTION, action);
            json.put(KEY_ACCOUNT_INDEX, accountIndex);
        } catch (JSONException e) {
            Log.e(TAG, "Failed to build request JSON for " + action);
            return;
        }
        mServiceRequester.sendServiceRequest(action, json.toString());
    }

    public void setInitialPermissionsEnabled(boolean enabled) {
        mIsInitialPermissionsEnabled.setValue(enabled);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        mServiceRequester = null;
    }
}
