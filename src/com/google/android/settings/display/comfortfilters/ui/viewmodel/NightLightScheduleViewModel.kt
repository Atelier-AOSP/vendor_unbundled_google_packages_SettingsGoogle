/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightCurrentStateUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightAutoModeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomEndTimeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomStartTimeUseCase
import com.google.android.settings.display.comfortfilters.domain.GetTemporaryScheduleStateUseCase
import com.google.android.settings.display.comfortfilters.domain.UpdateTemporaryScheduleStateUseCase
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

open class NightLightScheduleViewModel(
    private val getNightLightCurrentStateUseCase: GetNightLightCurrentStateUseCase,
    private val updateTemporaryScheduleStateUseCase: UpdateTemporaryScheduleStateUseCase,
    private val getTemporaryScheduleStateUseCase: GetTemporaryScheduleStateUseCase,
    private val updateNightLightAutoModeUseCase: UpdateNightLightAutoModeUseCase,
    private val updateNightLightCustomStartTimeUseCase: UpdateNightLightCustomStartTimeUseCase,
    private val updateNightLightCustomEndTimeUseCase: UpdateNightLightCustomEndTimeUseCase,
) : ViewModel() {

    private val _autoMode = MutableStateFlow(0)
    val autoMode: StateFlow<Int> = _autoMode

    private val _customStartTime = MutableStateFlow(LocalTime.MIN)
    val customStartTime: StateFlow<LocalTime> = _customStartTime

    private val _customEndTime = MutableStateFlow(LocalTime.MIN)
    val customEndTime: StateFlow<LocalTime> = _customEndTime

    init {
        viewModelScope.launch {
            val currentState = getNightLightCurrentStateUseCase()
            _autoMode.value = currentState.autoMode
            _customStartTime.value = currentState.customStartTime
            _customEndTime.value = currentState.customEndTime
            updateTemporaryScheduleStateUseCase(
                currentState.autoMode,
                currentState.customStartTime,
                currentState.customEndTime,
            )
        }
    }

    fun updateAutoMode(mode: Int) {
        viewModelScope.launch {
            val state = getTemporaryScheduleStateUseCase()
            updateTemporaryScheduleStateUseCase(mode, state.startTime, state.endTime)
            _autoMode.value = mode
        }
    }

    fun updateCustomStartTime(time: LocalTime) {
        viewModelScope.launch {
            val state = getTemporaryScheduleStateUseCase()
            updateTemporaryScheduleStateUseCase(state.autoMode, time, state.endTime)
            _customStartTime.value = time
        }
    }

    fun updateCustomEndTime(time: LocalTime) {
        viewModelScope.launch {
            val state = getTemporaryScheduleStateUseCase()
            updateTemporaryScheduleStateUseCase(state.autoMode, state.startTime, time)
            _customEndTime.value = time
        }
    }

    fun applyChanges() {
        viewModelScope.launch {
            val state = getTemporaryScheduleStateUseCase()
            updateNightLightAutoModeUseCase(state.autoMode)
            updateNightLightCustomStartTimeUseCase(state.startTime)
            updateNightLightCustomEndTimeUseCase(state.endTime)
        }
    }

    class Factory(
        private val getNightLightCurrentStateUseCase: GetNightLightCurrentStateUseCase,
        private val updateTemporaryScheduleStateUseCase: UpdateTemporaryScheduleStateUseCase,
        private val getTemporaryScheduleStateUseCase: GetTemporaryScheduleStateUseCase,
        private val updateNightLightAutoModeUseCase: UpdateNightLightAutoModeUseCase,
        private val updateNightLightCustomStartTimeUseCase: UpdateNightLightCustomStartTimeUseCase,
        private val updateNightLightCustomEndTimeUseCase: UpdateNightLightCustomEndTimeUseCase,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NightLightScheduleViewModel(
                getNightLightCurrentStateUseCase,
                updateTemporaryScheduleStateUseCase,
                getTemporaryScheduleStateUseCase,
                updateNightLightAutoModeUseCase,
                updateNightLightCustomStartTimeUseCase,
                updateNightLightCustomEndTimeUseCase,
            )
                as T
    }
}
