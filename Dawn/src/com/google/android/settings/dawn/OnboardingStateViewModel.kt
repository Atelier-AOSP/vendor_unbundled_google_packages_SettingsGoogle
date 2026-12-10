/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.android.settings.dawn.proto.MyCommuteOnboardingState
import kotlinx.coroutines.launch

class OnboardingStateViewModel(application: Application) : AndroidViewModel(application) {
    private val stateRepository = OnboardingStateRepository(application)
    private val onboardingStateManager = OnboardingStateManager()

    private val _stateLiveData = MutableLiveData<MyCommuteOnboardingState>()
    val onboardingState: LiveData<MyCommuteOnboardingState> = _stateLiveData

    private val _isInitialLoadComplete = MutableLiveData(false)
    val isInitialLoadComplete: LiveData<Boolean> = _isInitialLoadComplete

    fun loadInitialState() {
        if (_isInitialLoadComplete.value == true) {
            return
        }
        viewModelScope.launch {
            try {
                _stateLiveData.postValue(stateRepository.loadOnboardingState())
            } finally {
                _isInitialLoadComplete.postValue(true)
            }
        }
    }

    fun hasCompletedOnboarding(accountName: String): Boolean =
        onboardingStateManager.hasCompletedOnboarding(accountName, _stateLiveData.value)

    fun recordOnboardingCompletion(accountName: String) {
        val newState =
            onboardingStateManager.recordOnboardingCompletion(accountName, _stateLiveData.value)
        _stateLiveData.value = newState
        viewModelScope.launch {
            try {
                stateRepository.saveOnboardingState(newState)
                Log.d(TAG, "State saved successfully to file via coroutine.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save state to file via coroutine", e)
            }
        }
    }

    companion object {
        private const val TAG = "OnboardingStateViewModel"
    }
}
