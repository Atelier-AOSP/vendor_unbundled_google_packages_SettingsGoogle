/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.settings.dawn.proto.MyCommuteOnboardingState;

public class OnboardingStateViewModel extends AndroidViewModel {
    private static final String TAG = "OnboardingStateViewModel";

    private final MutableLiveData<Boolean> isLoaded;
    private final OnboardingStateManager mOnboardingStateManager;
    private final MutableLiveData<MyCommuteOnboardingState> mStateLiveData;
    private final OnboardingStateRepository mStateRepository;

    public OnboardingStateViewModel(Application application) {
        super(application);
        mStateLiveData = new MutableLiveData<>();
        isLoaded = new MutableLiveData<>(false);
        mStateRepository = new OnboardingStateRepository(application);
        mOnboardingStateManager = new OnboardingStateManager();
    }

    public void loadInitialState() {
        if (Boolean.TRUE.equals(isLoaded.getValue())) {
            return;
        }
        mStateRepository.loadOnboardingState(
                new OnboardingStateCallback() {
                    @Override
                    public void onStateLoaded(MyCommuteOnboardingState state) {
                        mStateLiveData.postValue(state);
                        isLoaded.postValue(true);
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Failed to load onboarding state", e);
                        mStateLiveData.postValue(MyCommuteOnboardingState.getDefaultInstance());
                        isLoaded.postValue(true);
                    }
                });
    }

    public LiveData<Boolean> isInitialLoadComplete() {
        return isLoaded;
    }

    public boolean hasCompletedOnboarding(String gaiaId) {
        return mOnboardingStateManager.hasCompletedOnboarding(gaiaId, mStateLiveData.getValue());
    }

    public void recordOnboardingCompletion(String gaiaId) {
        MyCommuteOnboardingState state =
                mOnboardingStateManager.recordOnboardingCompletion(
                        gaiaId, mStateLiveData.getValue());
        mStateLiveData.setValue(state);
        mStateRepository.saveOnboardingState(
                state,
                new OnboardingSaveCallback() {
                    @Override
                    public void onSaveComplete() {
                        Log.d(TAG, "State saved successfully to file.");
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Failed to save state to file", e);
                    }
                });
    }
}
