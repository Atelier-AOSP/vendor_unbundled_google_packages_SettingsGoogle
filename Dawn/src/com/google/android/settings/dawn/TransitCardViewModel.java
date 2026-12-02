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

public class TransitCardViewModel extends AndroidViewModel {
    private static final String TAG = "TransitCardViewModel";
    private static final String ACTION_IS_COUNTRY_ALLOWED =
            "IS_COUNTRY_ALLOWED_TO_CONFIG_TRANSIT_CARD";

    private final MutableLiveData<Boolean> mIsTransitCardAllowed;
    private MainServiceRequester mServiceRequester;

    public TransitCardViewModel(Application application) {
        super(application);
        mIsTransitCardAllowed = new MutableLiveData<>();
    }

    public LiveData<Boolean> getIsTransitCardAllowed() {
        return mIsTransitCardAllowed;
    }

    public void init(MainServiceRequester serviceRequester) {
        mServiceRequester = serviceRequester;
        requestIsCountryAllowedToConfigTransitCard();
    }

    public void handleServiceData(String dataJson) {
        try {
            boolean isAllowed = Boolean.parseBoolean(new JSONObject(dataJson).optString("DATA"));
            Log.d(TAG, "handleServiceData, isAllowed: " + isAllowed);
            mIsTransitCardAllowed.postValue(isAllowed);
        } catch (JSONException e) {
            Log.e(TAG, "Failed to parse transit card response JSON: " + e.getMessage());
            mIsTransitCardAllowed.postValue(false);
        }
    }

    private void requestIsCountryAllowedToConfigTransitCard() {
        if (mServiceRequester == null) {
            Log.e(TAG, "Service requester is not initialized.");
            mIsTransitCardAllowed.postValue(false);
            return;
        }
        JSONObject json = new JSONObject();
        try {
            json.put("ACTION", ACTION_IS_COUNTRY_ALLOWED);
            mServiceRequester.sendServiceRequest(ACTION_IS_COUNTRY_ALLOWED, json.toString());
        } catch (JSONException e) {
            Log.e(TAG, "Failed to build request JSON for " + ACTION_IS_COUNTRY_ALLOWED, e);
            mIsTransitCardAllowed.postValue(false);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        mServiceRequester = null;
    }
}
