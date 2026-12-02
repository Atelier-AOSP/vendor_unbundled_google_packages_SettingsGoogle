/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.app.TimePickerDialog
import android.app.settings.SettingsEnums
import android.content.res.Configuration
import android.hardware.display.ColorDisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.Log
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.recyclerview.widget.LinearLayoutManager
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.widget.SelectorWithWidgetPreference
import com.google.android.pixel.display.settingslib.nightlight.data.NightDisplayListenerProvider
import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepositoryImpl
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightCurrentStateUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightAutoModeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomEndTimeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomStartTimeUseCase
import com.google.android.settings.R
import com.google.android.settings.display.comfortfilters.data.NightLightScheduleTemporaryRepoImpl
import com.google.android.settings.display.comfortfilters.domain.GetTemporaryScheduleStateUseCase
import com.google.android.settings.display.comfortfilters.domain.UpdateTemporaryScheduleStateUseCase
import com.google.android.settings.display.comfortfilters.ui.viewmodel.NightLightScheduleViewModel
import java.time.LocalTime
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NightLightSchedulePreferenceFragment : SettingsPreferenceFragment() {

    private lateinit var noneSelector: SelectorWithWidgetPreference
    private lateinit var sunsetSunriseSelector: SelectorWithWidgetPreference
    private lateinit var customSelector: SelectorWithWidgetPreference
    private lateinit var startTimePreference: Preference
    private lateinit var endTimePreference: Preference
    private var nightLightScheduleViewModel: NightLightScheduleViewModel? = null

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.night_light_schedule_preferences, rootKey)
        noneSelector = requireNotNull(findPreference(KEY_NONE))
        sunsetSunriseSelector = requireNotNull(findPreference(KEY_SUNSET_TO_SUNRISE))
        customSelector = requireNotNull(findPreference(KEY_CUSTOM))
        startTimePreference = requireNotNull(findPreference(KEY_START_TIME))
        endTimePreference = requireNotNull(findPreference(KEY_END_TIME))
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val colorDisplayManager = requireContext().getSystemService(ColorDisplayManager::class.java)
        val handler = Handler(Looper.getMainLooper())
        val nightDisplayListenerProvider = NightDisplayListenerProvider(requireContext(), handler)
        val nightLightRepository =
            NightLightRepositoryImpl(
                colorDisplayManager,
                requireContext(),
                nightDisplayListenerProvider,
            )
        val temporaryRepo = NightLightScheduleTemporaryRepoImpl()
        val parentFragment = parentFragment
        if (parentFragment == null) {
            Log.e(TAG, "parentFragment is null")
            return
        }
        // Shared with NightLightScheduleDialog, which applies the temporary state on Done.
        nightLightScheduleViewModel =
            ViewModelProvider(
                    parentFragment,
                    NightLightScheduleViewModel.Factory(
                        GetNightLightCurrentStateUseCase(nightLightRepository),
                        UpdateTemporaryScheduleStateUseCase(temporaryRepo),
                        GetTemporaryScheduleStateUseCase(temporaryRepo),
                        UpdateNightLightAutoModeUseCase(nightLightRepository),
                        UpdateNightLightCustomStartTimeUseCase(nightLightRepository),
                        UpdateNightLightCustomEndTimeUseCase(nightLightRepository),
                    ),
                )
                .get(NightLightScheduleViewModel::class.java)
        lifecycleScope.launch {
            nightLightScheduleViewModel?.let { viewModel ->
                viewModel.autoMode.collectLatest { updatePreferencesState() }
            }
        }
        lifecycleScope.launch {
            nightLightScheduleViewModel?.let { viewModel ->
                viewModel.customStartTime.collectLatest { updatePreferencesState() }
            }
        }
        lifecycleScope.launch {
            nightLightScheduleViewModel?.let { viewModel ->
                viewModel.customEndTime.collectLatest { updatePreferencesState() }
            }
        }
    }

    override fun onBindPreferences() {
        super.onBindPreferences()
        listView?.layoutManager =
            object : LinearLayoutManager(requireContext()) {
                override fun canScrollVertically(): Boolean =
                    resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
        updatePreferencesState()
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            KEY_NONE ->
                nightLightScheduleViewModel?.updateAutoMode(ColorDisplayManager.AUTO_MODE_DISABLED)
            KEY_SUNSET_TO_SUNRISE ->
                nightLightScheduleViewModel?.updateAutoMode(ColorDisplayManager.AUTO_MODE_TWILIGHT)
            KEY_CUSTOM ->
                nightLightScheduleViewModel?.updateAutoMode(
                    ColorDisplayManager.AUTO_MODE_CUSTOM_TIME
                )
            KEY_START_TIME -> {
                showTimePicker(isStartTime = true)
                return true
            }
            KEY_END_TIME -> {
                showTimePicker(isStartTime = false)
                return true
            }
        }
        updatePreferencesState()
        return super.onPreferenceTreeClick(preference)
    }

    private fun updatePreferencesState() {
        val autoMode =
            nightLightScheduleViewModel?.autoMode?.value ?: ColorDisplayManager.AUTO_MODE_DISABLED
        noneSelector.isChecked = autoMode == ColorDisplayManager.AUTO_MODE_DISABLED
        sunsetSunriseSelector.isChecked = autoMode == ColorDisplayManager.AUTO_MODE_TWILIGHT
        customSelector.isChecked = autoMode == ColorDisplayManager.AUTO_MODE_CUSTOM_TIME
        val isCustom = autoMode == ColorDisplayManager.AUTO_MODE_CUSTOM_TIME
        startTimePreference.isEnabled = isCustom
        endTimePreference.isEnabled = isCustom
        startTimePreference.summary =
            getFormattedTimeString(
                nightLightScheduleViewModel?.customStartTime?.value ?: LocalTime.MIN
            )
        endTimePreference.summary =
            getFormattedTimeString(
                nightLightScheduleViewModel?.customEndTime?.value ?: LocalTime.MIN
            )
    }

    fun getFormattedTimeString(localTime: LocalTime): String {
        val timeFormat = DateFormat.getTimeFormat(context)
        timeFormat.timeZone = TimeZone.getTimeZone("UTC")
        val calendar = Calendar.getInstance()
        calendar.timeZone = timeFormat.timeZone
        calendar.set(Calendar.HOUR_OF_DAY, localTime.hour)
        calendar.set(Calendar.MINUTE, localTime.minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return timeFormat.format(calendar.time)
    }

    private fun showTimePicker(isStartTime: Boolean) {
        Calendar.getInstance()
        val time =
            if (isStartTime) {
                nightLightScheduleViewModel?.customStartTime?.value ?: LocalTime.MIN
            } else {
                nightLightScheduleViewModel?.customEndTime?.value ?: LocalTime.MIN
            }
        TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val selectedTime = LocalTime.of(hourOfDay, minute)
                    if (isStartTime) {
                        nightLightScheduleViewModel?.updateCustomStartTime(selectedTime)
                    } else {
                        nightLightScheduleViewModel?.updateCustomEndTime(selectedTime)
                    }
                    updatePreferencesState()
                },
                time.hour,
                time.minute,
                DateFormat.is24HourFormat(context),
            )
            .show()
    }

    private companion object {
        const val TAG = "NightLightSchedulePreferenceFragment"
        const val KEY_NONE = "night_light_none_key"
        const val KEY_SUNSET_TO_SUNRISE = "night_light_sunset_to_sunrise_key"
        const val KEY_CUSTOM = "night_light_custom_key"
        const val KEY_START_TIME = "night_light_start_time_key"
        const val KEY_END_TIME = "night_light_end_time_key"
    }
}
