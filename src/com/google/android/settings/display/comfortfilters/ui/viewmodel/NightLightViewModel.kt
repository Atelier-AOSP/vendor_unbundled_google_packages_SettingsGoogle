/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightCurrentStateUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightEventsUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.NightLightEvent
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightActivatedUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightAutoModeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightColorTemperatureUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomEndTimeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomStartTimeUseCase
import java.time.LocalTime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

open class NightLightViewModel(
    private val getNightLightEventsUseCase: GetNightLightEventsUseCase,
    private val getNightLightCurrentStateUseCase: GetNightLightCurrentStateUseCase,
    private val updateNightLightActivatedUseCase: UpdateNightLightActivatedUseCase,
    private val updateNightLightAutoModeUseCase: UpdateNightLightAutoModeUseCase,
    private val updateNightLightCustomStartTimeUseCase: UpdateNightLightCustomStartTimeUseCase,
    private val updateNightLightCustomEndTimeUseCase: UpdateNightLightCustomEndTimeUseCase,
    private val updateNightLightColorTemperatureUseCase: UpdateNightLightColorTemperatureUseCase,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _isActivated = MutableStateFlow(false)
    open val isActivated: StateFlow<Boolean> = _isActivated

    private val _autoMode = MutableStateFlow(0)
    open val autoMode: StateFlow<Int> = _autoMode

    private val _customStartTime = MutableStateFlow(LocalTime.MIN)
    val customStartTime: StateFlow<LocalTime> = _customStartTime

    private val _customEndTime = MutableStateFlow(LocalTime.MIN)
    val customEndTime: StateFlow<LocalTime> = _customEndTime

    private val _colorTemperatureIntensity = MutableStateFlow(0.5f)
    open val colorTemperatureIntensity: StateFlow<Float> = _colorTemperatureIntensity

    init {
        viewModelScope.launch(dispatcher) {
            val currentState = getNightLightCurrentStateUseCase()
            _isActivated.value = currentState.isActivated
            _autoMode.value = currentState.autoMode
            _customStartTime.value = currentState.customStartTime
            _customEndTime.value = currentState.customEndTime
            _colorTemperatureIntensity.value = currentState.colorTemperatureIntensity
            getNightLightEventsUseCase().collectLatest { event ->
                when (event) {
                    is NightLightEvent.Activated -> _isActivated.value = event.isActivated
                    is NightLightEvent.AutoMode -> _autoMode.value = event.autoMode
                    is NightLightEvent.CustomStartTime -> _customStartTime.value = event.startTime
                    is NightLightEvent.CustomEndTime -> _customEndTime.value = event.endTime
                    is NightLightEvent.ColorTemperatureIntensity ->
                        _colorTemperatureIntensity.value = event.colorTemperatureIntensity
                }
            }
        }
    }

    open fun setActivated(activated: Boolean) {
        viewModelScope.launch(dispatcher) { updateNightLightActivatedUseCase(activated) }
    }

    open fun setColorTemperature(colorTemperatureIntensity: Float) {
        viewModelScope.launch(dispatcher) {
            updateNightLightColorTemperatureUseCase(colorTemperatureIntensity)
        }
    }

    class Factory(
        private val getNightLightEventsUseCase: GetNightLightEventsUseCase,
        private val getNightLightCurrentStateUseCase: GetNightLightCurrentStateUseCase,
        private val updateNightLightActivatedUseCase: UpdateNightLightActivatedUseCase,
        private val updateNightLightAutoModeUseCase: UpdateNightLightAutoModeUseCase,
        private val updateNightLightCustomStartTimeUseCase: UpdateNightLightCustomStartTimeUseCase,
        private val updateNightLightCustomEndTimeUseCase: UpdateNightLightCustomEndTimeUseCase,
        private val updateNightLightColorTemperatureUseCase:
            UpdateNightLightColorTemperatureUseCase,
        private val dispatcher: CoroutineDispatcher,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NightLightViewModel(
                getNightLightEventsUseCase,
                getNightLightCurrentStateUseCase,
                updateNightLightActivatedUseCase,
                updateNightLightAutoModeUseCase,
                updateNightLightCustomStartTimeUseCase,
                updateNightLightCustomEndTimeUseCase,
                updateNightLightColorTemperatureUseCase,
                dispatcher,
            )
                as T
    }
}
