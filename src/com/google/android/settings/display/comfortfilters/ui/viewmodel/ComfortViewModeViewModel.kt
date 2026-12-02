/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.pixel.display.settingslib.comfortview.domain.GetAmbientAdaptationEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.GetComfortViewEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.GetPreferredIntensityUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdateAmbientAdaptationUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdateComfortViewEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdatePreferredIntensityUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

open class ComfortViewModeViewModel(
    private val context: Context,
    private val getAmbientAdaptationEnabledUseCase: GetAmbientAdaptationEnabledUseCase,
    private val updateAmbientAdaptationUseCase: UpdateAmbientAdaptationUseCase,
    private val getComfortViewEnabledUseCase: GetComfortViewEnabledUseCase,
    private val updateComfortViewEnabledUseCase: UpdateComfortViewEnabledUseCase,
    private val getPreferredIntensityUseCase: GetPreferredIntensityUseCase,
    private val updatePreferredIntensityUseCase: UpdatePreferredIntensityUseCase,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _isComfortViewEnabled = MutableStateFlow(false)
    open val isComfortViewEnabled: StateFlow<Boolean> = _isComfortViewEnabled

    private val _isAmbientAdaptationEnabled = MutableStateFlow(false)
    open val isAmbientAdaptationEnabled: StateFlow<Boolean> = _isAmbientAdaptationEnabled

    private val _preferredIntensity = MutableStateFlow(0.5f)
    open val preferredIntensity: StateFlow<Float> = _preferredIntensity

    init {
        viewModelScope.launch(dispatcher) {
            getComfortViewEnabledUseCase().collectLatest { _isComfortViewEnabled.value = it }
        }
        viewModelScope.launch(dispatcher) {
            getAmbientAdaptationEnabledUseCase().collectLatest {
                _isAmbientAdaptationEnabled.value = it
            }
        }
        viewModelScope.launch(dispatcher) {
            getPreferredIntensityUseCase().collectLatest { _preferredIntensity.value = it }
        }
    }

    open fun updateComfortViewEnabled(enabled: Boolean) {
        viewModelScope.launch(dispatcher) { updateComfortViewEnabledUseCase(enabled) }
    }

    open fun updateAmbientAdaptation(enabled: Boolean) {
        viewModelScope.launch(dispatcher) { updateAmbientAdaptationUseCase(enabled) }
    }

    open fun updatePreferredIntensity(intensity: Float) {
        viewModelScope.launch(dispatcher) { updatePreferredIntensityUseCase(intensity) }
    }

    class Factory(
        private val context: Context,
        private val getAmbientAdaptationEnabledUseCase: GetAmbientAdaptationEnabledUseCase,
        private val updateAmbientAdaptationUseCase: UpdateAmbientAdaptationUseCase,
        private val getComfortViewEnabledUseCase: GetComfortViewEnabledUseCase,
        private val updateComfortViewEnabledUseCase: UpdateComfortViewEnabledUseCase,
        private val getPreferredIntensityUseCase: GetPreferredIntensityUseCase,
        private val updatePreferredIntensityUseCase: UpdatePreferredIntensityUseCase,
        private val dispatcher: CoroutineDispatcher,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ComfortViewModeViewModel(
                context,
                getAmbientAdaptationEnabledUseCase,
                updateAmbientAdaptationUseCase,
                getComfortViewEnabledUseCase,
                updateComfortViewEnabledUseCase,
                getPreferredIntensityUseCase,
                updatePreferredIntensityUseCase,
                dispatcher,
            )
                as T
    }
}
