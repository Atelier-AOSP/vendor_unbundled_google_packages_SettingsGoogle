/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.color

import android.graphics.Color
import android.os.UserHandle
import android.provider.ContactsContract
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.settings.system.lights.domain.LightAnimationSettingStore
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LightAnimationsColorPickerViewModel(
    private val lightsController: LightsController,
    private val logger: LightAnimationsColorPickerLogger,
    private val colorProvider: LightAnimationColorProvider,
    private val settingStore: LightAnimationSettingStore?,
) : ViewModel() {

    private val _contactName = MutableStateFlow<String?>(null)
    val contactName: StateFlow<String?> = _contactName.asStateFlow()

    private val _modeNight = MutableStateFlow(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    val modeNight: StateFlow<Int> = _modeNight.asStateFlow()

    private val _isEnabled = MutableStateFlow(true)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _isCallsSettingEnabled = MutableStateFlow(true)
    val isCallsSettingEnabled: StateFlow<Boolean> = _isCallsSettingEnabled.asStateFlow()

    private val _isMessagesSettingEnabled = MutableStateFlow(true)
    val isMessagesSettingEnabled: StateFlow<Boolean> = _isMessagesSettingEnabled.asStateFlow()

    private val _isCallsEnabled = MutableStateFlow(true)
    val isCallsEnabled: StateFlow<Boolean> = _isCallsEnabled.asStateFlow()

    private val _isMessagesEnabled = MutableStateFlow(true)
    val isMessagesEnabled: StateFlow<Boolean> = _isMessagesEnabled.asStateFlow()

    val displayColors: List<ConfigColor> = colorProvider.colorList

    private val defaultColor: ConfigColor = colorProvider.getDefaultColor()

    val defaultColorInt: Int
        get() = colorProvider.getDefaultColor().colorInt

    private val _selectedColor = MutableStateFlow<ConfigColor?>(defaultColor)
    val selectedColor: StateFlow<ConfigColor?> = _selectedColor.asStateFlow()

    val isShowingPreview: StateFlow<Boolean> = lightsController.isShowingLights

    fun isMainSwitchEnabled(userId: Int = UserHandle.myUserId()): Boolean =
        settingStore?.isMainSwitchEnabled(userId) ?: true

    fun refreshSettingsState(userId: Int = UserHandle.myUserId()) {
        if (isMessagingLightsEnabled() && settingStore != null) {
            _isCallsSettingEnabled.value = settingStore.isFavoriteCallsEnabled(userId)
            _isMessagesSettingEnabled.value = settingStore.isFavoriteMessagesEnabled(userId)
        }
    }

    fun isMessagingLightsEnabled(): Boolean =
        LightAvailabilityChecker.isFavoritesMessageLightsEnabled()

    fun updateState(contactName: String?, color: Int, modeNight: Int) {
        _contactName.value = contactName
        _modeNight.value = modeNight
        _isEnabled.value = color != Color.TRANSPARENT
        _selectedColor.value = findColor(color)
    }

    fun updateState(
        contactName: String?,
        color: Int,
        modeNight: Int,
        isCallsEnabled: Boolean,
        isMessagesEnabled: Boolean,
    ) {
        _contactName.value = contactName
        _modeNight.value = modeNight
        _isCallsEnabled.value = isCallsEnabled
        _isMessagesEnabled.value = isMessagesEnabled
        _selectedColor.value = findColor(color)
    }

    private fun findColor(color: Int): ConfigColor =
        displayColors.find { it.colorInt == color } ?: defaultColor

    fun onEnabledChange(enabled: Boolean) {
        _isEnabled.value = enabled
    }

    fun onCallsEnabledChange(enabled: Boolean) {
        _isCallsEnabled.value = enabled
        if (isMessagingLightsEnabled()) logger.logCallsToggle(enabled)
    }

    fun onMessagesEnabledChange(enabled: Boolean) {
        _isMessagesEnabled.value = enabled
        if (isMessagingLightsEnabled()) logger.logMessagesToggle(enabled)
    }

    fun onColorSelect(color: ConfigColor) {
        _selectedColor.value = color
        if (isShowingPreview.value) previewLights()
    }

    fun previewLights() {
        lightsController.start(checkNotNull(_selectedColor.value).colorInt, viewModelScope)
    }

    fun stopLights() {
        lightsController.stop()
    }

    override fun onCleared() {
        super.onCleared()
        stopLights()
    }

    fun logStarted() {
        logger.logStarted()
    }

    fun logCancelled() {
        logger.logCancelled()
    }

    fun logResultOk() {
        logger.logResultOk(getReturnColor())
    }

    @StringRes
    fun getContentDescriptionResId(name: String): Int =
        colorProvider.getContentDescriptionResId(name)

    fun getReturnColor(): Int =
        if (isMessagingLightsEnabled() || _isEnabled.value) {
            (_selectedColor.value ?: defaultColor).colorInt
        } else {
            Color.TRANSPARENT
        }

    fun getReturnColorName(): String {
        val name = (_selectedColor.value ?: defaultColor).name
        return if (isMessagingLightsEnabled() || _isEnabled.value) {
            name
        } else {
            ContactsContract.COLOR_NONE
        }
    }

    class Factory(
        private val lightsController: LightsController,
        private val logger: LightAnimationsColorPickerLogger,
        private val colorProvider: LightAnimationColorProvider,
        private val settingStore: LightAnimationSettingStore?,
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LightAnimationsColorPickerViewModel::class.java)) {
                return LightAnimationsColorPickerViewModel(
                    lightsController,
                    logger,
                    colorProvider,
                    settingStore,
                )
                    as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
