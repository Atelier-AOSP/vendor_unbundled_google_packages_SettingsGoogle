/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.accounts.Account;
import android.app.Application;
import android.app.settings.SettingsEnums;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.android.settings.overlay.FeatureFactory;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserAddressesViewModel extends AndroidViewModel {
    private static final String TAG = "UserAddressesViewModel";
    static final String ACTION_GET_HOME_ADDRESS = "GET_HOME_ADDRESS";
    static final String ACTION_GET_WORK_ADDRESS = "GET_WORK_ADDRESS";
    private static final String ACTION_GET_ACCOUNT_INDEX = "GET_ACCOUNT_INDEX";
    private static final int RESPONSE_CODE_OK = 200;
    private static final int RESPONSE_CODE_NETWORK_ERROR = 402;
    private static final int RESPONSE_CODE_UNKNOWN = -999;
    static final int ACCOUNT_INDEX_UNKNOWN = -100;
    private static final int MAX_DNS_RETRIES = 3;
    private static final long INITIAL_RETRY_DELAY_MS = 1000L;
    private static final long MAX_RETRY_DELAY_MS = 30000L;

    private final MutableLiveData<Integer> mAccountIndex;
    private AccountInfoViewModel mAccountInfoViewModel;
    private final Map<String, RequestRetryState> mClientApiRetryStates;
    private final Handler mClientRetryHandler;
    private final MutableLiveData<AddressData> mHomeAddress;
    private MainServiceRequester mServiceRequester;
    private final MutableLiveData<AddressData> mWorkAddress;

    static class RequestRetryState {
        final int mAccountIdx;
        int mCurrentAttempt = 0;
        final String mOriginalAction;
        Runnable mRetryRunnable;

        RequestRetryState(String originalAction, int accountIdx) {
            mOriginalAction = originalAction;
            mAccountIdx = accountIdx;
        }

        public String getKey() {
            return mOriginalAction + "_" + mAccountIdx;
        }
    }

    public UserAddressesViewModel(Application application) {
        super(application);
        mAccountIndex = new MutableLiveData<>();
        mHomeAddress = new MutableLiveData<>();
        mWorkAddress = new MutableLiveData<>();
        mClientApiRetryStates = new ConcurrentHashMap<>();
        mClientRetryHandler = new Handler(Looper.getMainLooper());
    }

    public LiveData<Integer> getAccountIndex() {
        return mAccountIndex;
    }

    public LiveData<AddressData> getHomeAddress() {
        return mHomeAddress;
    }

    public LiveData<AddressData> getWorkAddress() {
        return mWorkAddress;
    }

    public void init(
            MainServiceRequester serviceRequester, AccountInfoViewModel accountInfoViewModel) {
        mServiceRequester = serviceRequester;
        mAccountInfoViewModel = accountInfoViewModel;
        requestAccountIndex();
    }

    public void handleServiceData(String dataJson) {
        try {
            JSONObject json = new JSONObject(dataJson);
            String action = json.optString("ACTION", "UNKNOWN_ACTION_RECEIVED");
            int responseCode = json.optInt("RESPONSE_CODE", RESPONSE_CODE_UNKNOWN);
            String data = json.optString("DATA", null);
            Log.d(TAG, "action: " + action + ", responseCode: " + responseCode);
            if (responseCode == RESPONSE_CODE_OK) {
                handleSuccessResponse(action, data, dataJson);
            } else {
                handleErrorResponse(action, data, responseCode);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Failed to parse the service callback JSON:" + e.getMessage());
        }
    }

    private void handleSuccessResponse(String action, String data, String dataJson) {
        if (data == null) {
            Log.w(TAG, "Successful response has no data for action: " + action);
            return;
        }
        try {
            JSONObject result = new JSONObject(data);
            switch (action) {
                case ACTION_GET_ACCOUNT_INDEX:
                    {
                        String accountIndex = result.optString("accountIndex", null);
                        int index;
                        if (accountIndex == null || "null".equals(accountIndex)) {
                            index = ACCOUNT_INDEX_UNKNOWN;
                        } else {
                            index = Integer.parseInt(accountIndex);
                            OnboardingUtils.setActiveAccount(getApplication(), index);
                        }
                        mAccountIndex.postValue(index);
                        if (mAccountInfoViewModel == null) {
                            return;
                        }
                        Account activeAccount = OnboardingUtils.getActiveAccount(getApplication());
                        if (activeAccount == null) {
                            return;
                        }
                        Log.d(TAG, "pre-fetching avatar");
                        mAccountInfoViewModel.fetchAccountAvatar(activeAccount.name);
                        break;
                    }
                case ACTION_GET_HOME_ADDRESS:
                case ACTION_GET_WORK_ADDRESS:
                    {
                        String key = getRetryKey(action);
                        RequestRetryState retryState = mClientApiRetryStates.get(key);
                        if (retryState != null) {
                            Log.d(
                                    TAG,
                                    "Successful response, retry count: "
                                            + retryState.mCurrentAttempt);
                            logDnsRetry(retryState);
                            cleanupRequestRetryState(key, retryState);
                        }
                        String address = result.optString("formattedAddress", null);
                        AddressData addressData =
                                new AddressData(
                                        address != null && !address.isEmpty()
                                                ? AddressData.Status.SUCCESS
                                                : AddressData.Status.EMPTY,
                                        address);
                        if (action.equals(ACTION_GET_HOME_ADDRESS)) {
                            mHomeAddress.postValue(addressData);
                        } else {
                            mWorkAddress.postValue(addressData);
                        }
                        Log.d(TAG, "Address data updated successfully for " + action);
                        break;
                    }
                default:
                    Log.w(TAG, "Received unknown ACTION callback：" + action);
                    break;
            }
        } catch (JSONException e) {
            Log.e(
                    TAG,
                    "Failed to parse data for successful response, action: "
                            + action
                            + ", error: "
                            + e.getMessage());
        }
    }

    private void handleErrorResponse(String action, String data, int responseCode) {
        if (data == null) {
            data = "Unknown error.";
        }
        boolean isDnsError =
                responseCode == RESPONSE_CODE_NETWORK_ERROR
                        && data.contains("Unable to resolve host");
        if (!isAddressAction(action)) {
            Log.e(
                    TAG,
                    "Error response for action: "
                            + action
                            + ", code: "
                            + responseCode
                            + ", msg: "
                            + data);
            return;
        }
        String key = getRetryKey(action);
        RequestRetryState retryState = mClientApiRetryStates.get(key);
        if (isDnsError) {
            Log.w(TAG, "Received DNS error for " + key + ", attempting retry.");
            if (retryState == null || retryState.mCurrentAttempt == 0) {
                Log.w(TAG, "Received DNS error, update UI");
                postAddress(action, new AddressData(AddressData.Status.ERROR_CANNOT_FETCH, null));
            }
            if (retryState == null) {
                retryState =
                        new RequestRetryState(
                                action, OnboardingUtils.getActiveAccountIndex(getApplication()));
                mClientApiRetryStates.put(key, retryState);
            }
            handleClientApiDnsRetry(retryState);
            return;
        }
        Log.d(TAG, "Non-DNS error for " + key + ": " + data);
        if (retryState != null) {
            cleanupRequestRetryState(key, retryState);
        }
        if (responseCode == RESPONSE_CODE_NETWORK_ERROR) {
            postAddress(action, new AddressData(AddressData.Status.EMPTY, null));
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
        if (isAddressAction(action)) {
            String key = getRetryKey(action);
            RequestRetryState retryState = mClientApiRetryStates.get(key);
            if (retryState != null) {
                cleanupRequestRetryState(key, retryState);
            }
        }
    }

    private int parseErrorCode(String errorCode) {
        try {
            return Integer.parseInt(errorCode);
        } catch (NumberFormatException e) {
            Log.e(TAG, "Received an invalid errorCode format： " + errorCode);
            return RESPONSE_CODE_UNKNOWN;
        }
    }

    public void requestAccountIndex() {
        if (mServiceRequester == null) {
            Log.e(TAG, "requestAccountIndex: The service requester is not initialized.");
            return;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("ACTION", ACTION_GET_ACCOUNT_INDEX);
        } catch (JSONException e) {
            Log.e(TAG, "requestAccountIndex: Failed to build request JSON.");
            return;
        }
        mServiceRequester.sendServiceRequest(ACTION_GET_ACCOUNT_INDEX, json.toString());
    }

    public void requestHomeAddress(int accountIndex, String versionInfo) {
        handleAddressRequest(ACTION_GET_HOME_ADDRESS, accountIndex, versionInfo);
    }

    public void requestWorkAddress(int accountIndex, String versionInfo) {
        handleAddressRequest(ACTION_GET_WORK_ADDRESS, accountIndex, versionInfo);
    }

    private void handleAddressRequest(String action, int accountIndex, String versionInfo) {
        String key = action + "_" + accountIndex;
        RequestRetryState retryState =
                mClientApiRetryStates.computeIfAbsent(
                        key, k -> new RequestRetryState(action, accountIndex));
        Runnable retryRunnable = retryState.mRetryRunnable;
        if (retryRunnable != null && mClientRetryHandler.hasCallbacks(retryRunnable)) {
            Log.d(TAG, "Request for " + key + " is already pending retry. Skipping new request.");
            return;
        }
        Log.d(TAG, "Initiating request for " + key + ".");
        retryState.mCurrentAttempt = 0;
        sendAddressServiceRequest(retryState, versionInfo);
    }

    private void sendAddressServiceRequest(RequestRetryState retryState, String versionInfo) {
        Log.d(
                TAG,
                "Sending address request for "
                        + retryState.mOriginalAction
                        + " (attempt "
                        + retryState.mCurrentAttempt
                        + ").");
        JSONObject json = new JSONObject();
        try {
            json.put("ACTION", retryState.mOriginalAction);
            json.put("ACCOUNT_INDEX", retryState.mAccountIdx);
            if (versionInfo != null) {
                json.put("versionInfo", versionInfo);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request JSON: " + e.getMessage());
            cleanupRequestRetryState(retryState.getKey(), retryState);
            return;
        }
        if (mServiceRequester != null) {
            mClientRetryHandler.post(() ->
                    mServiceRequester.sendServiceRequest(
                            retryState.mOriginalAction, json.toString()));
        } else {
            Log.e(TAG, "Service requester not available.");
            cleanupRequestRetryState(retryState.getKey(), retryState);
        }
    }

    private void handleClientApiDnsRetry(RequestRetryState retryState) {
        Log.e(
                TAG,
                "DNS failure for action "
                        + retryState.mOriginalAction
                        + " (attempt "
                        + retryState.mCurrentAttempt
                        + "): ");
        int attempt = retryState.mCurrentAttempt;
        if (attempt < MAX_DNS_RETRIES) {
            retryState.mCurrentAttempt = attempt + 1;
            long delayMs =
                    Math.min(
                            (long) (Math.pow(2.0d, attempt) * INITIAL_RETRY_DELAY_MS),
                            MAX_RETRY_DELAY_MS);
            Log.w(
                    TAG,
                    "Retrying "
                            + retryState.mOriginalAction
                            + " (attempt "
                            + retryState.mCurrentAttempt
                            + ") in "
                            + delayMs
                            + "ms.");
            Runnable retryRunnable = () -> sendAddressServiceRequest(retryState, null);
            retryState.mRetryRunnable = retryRunnable;
            mClientRetryHandler.postDelayed(retryRunnable, delayMs);
            return;
        }
        Log.e(TAG, "Max DNS retry attempts reached for " + retryState.mOriginalAction);
        logDnsRetry(retryState);
        cleanupRequestRetryState(retryState.getKey(), retryState);
    }

    private void logDnsRetry(RequestRetryState retryState) {
        FeatureFactory.getFeatureFactory()
                .getMetricsFeatureProvider()
                .action(
                        getApplication(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_DNS_ERROR_RETRY,
                        retryState.mCurrentAttempt);
    }

    private void cleanupRequestRetryState(String key, RequestRetryState retryState) {
        mClientApiRetryStates.remove(key);
        if (retryState != null && retryState.mRetryRunnable != null) {
            mClientRetryHandler.removeCallbacks(retryState.mRetryRunnable);
        }
        Log.d(TAG, "Cleaned up retry state for " + key);
    }

    private static boolean isAddressAction(String action) {
        return action.equals(ACTION_GET_HOME_ADDRESS) || action.equals(ACTION_GET_WORK_ADDRESS);
    }

    private String getRetryKey(String action) {
        return action + "_" + OnboardingUtils.getActiveAccountIndex(getApplication());
    }

    private void postAddress(String action, AddressData addressData) {
        if (action.equals(ACTION_GET_HOME_ADDRESS)) {
            mHomeAddress.postValue(addressData);
        } else {
            mWorkAddress.postValue(addressData);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        mClientRetryHandler.removeCallbacksAndMessages(null);
        mClientApiRetryStates.clear();
        Log.d(TAG, "onCleared: retry resources cleared.");
    }
}
