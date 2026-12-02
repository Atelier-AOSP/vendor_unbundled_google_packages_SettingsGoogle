/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.app.settings.SettingsEnums
import android.content.Context
import android.hardware.display.ColorDisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewRepositoryImpl
import com.google.android.pixel.display.settingslib.comfortview.data.ComfortViewSettingsDataSourceImpl
import com.google.android.pixel.display.settingslib.comfortview.domain.GetAmbientAdaptationEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.GetComfortViewEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.GetPreferredIntensityUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdateAmbientAdaptationUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdateComfortViewEnabledUseCase
import com.google.android.pixel.display.settingslib.comfortview.domain.UpdatePreferredIntensityUseCase
import com.google.android.pixel.display.settingslib.comfortview.isComfortViewAvailableInSettings
import com.google.android.pixel.display.settingslib.nightlight.data.NightDisplayListenerProvider
import com.google.android.pixel.display.settingslib.nightlight.data.NightLightRepositoryImpl
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightCurrentStateUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.GetNightLightEventsUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightActivatedUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightAutoModeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightColorTemperatureUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomEndTimeUseCase
import com.google.android.pixel.display.settingslib.nightlight.domain.UpdateNightLightCustomStartTimeUseCase
import com.google.android.settings.R
import com.google.android.settings.display.comfortfilters.ui.viewmodel.ComfortViewModeViewModel
import com.google.android.settings.display.comfortfilters.ui.viewmodel.NightLightViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@SearchIndexable
class ComfortFiltersFragment : DashboardFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        setUpComfortView()
        setUpNightLight()
        updatePreferenceStates()
    }

    private fun setUpNightLight() {
        val colorDisplayManager = requireContext().getSystemService(ColorDisplayManager::class.java)
        val handler = Handler(Looper.getMainLooper())
        val nightDisplayListenerProvider = NightDisplayListenerProvider(requireContext(), handler)
        val nightLightRepository =
            NightLightRepositoryImpl(
                colorDisplayManager,
                requireContext(),
                nightDisplayListenerProvider,
            )
        val nightLightViewModel =
            ViewModelProvider(
                    this,
                    NightLightViewModel.Factory(
                        GetNightLightEventsUseCase(nightLightRepository),
                        GetNightLightCurrentStateUseCase(nightLightRepository),
                        UpdateNightLightActivatedUseCase(nightLightRepository),
                        UpdateNightLightAutoModeUseCase(nightLightRepository),
                        UpdateNightLightCustomStartTimeUseCase(nightLightRepository),
                        UpdateNightLightCustomEndTimeUseCase(nightLightRepository),
                        UpdateNightLightColorTemperatureUseCase(nightLightRepository),
                        Dispatchers.IO,
                    ),
                )
                .get(NightLightViewModel::class.java)
        use(NightLightSwitchController::class.java).setViewModel(nightLightViewModel)
        use(NightLightIntensityController::class.java).setViewModel(nightLightViewModel)
        use(NightLightScheduleController::class.java).setViewModel(nightLightViewModel)
        use(NightLightScheduleController::class.java).setHostFragment(this)
        lifecycleScope.launch {
            nightLightViewModel.isActivated.collectLatest { updatePreferenceStates() }
        }
        lifecycleScope.launch {
            nightLightViewModel.autoMode.collectLatest { updatePreferenceStates() }
        }
        lifecycleScope.launch {
            nightLightViewModel.colorTemperatureIntensity.collectLatest { updatePreferenceStates() }
        }
    }

    private fun setUpComfortView() {
        val comfortViewRepository =
            ComfortViewRepositoryImpl(ComfortViewSettingsDataSourceImpl(requireContext()))
        val comfortViewViewModel =
            ViewModelProvider(
                    this,
                    ComfortViewModeViewModel.Factory(
                        requireContext(),
                        GetAmbientAdaptationEnabledUseCase(comfortViewRepository),
                        UpdateAmbientAdaptationUseCase(comfortViewRepository),
                        GetComfortViewEnabledUseCase(comfortViewRepository),
                        UpdateComfortViewEnabledUseCase(comfortViewRepository),
                        GetPreferredIntensityUseCase(comfortViewRepository),
                        UpdatePreferredIntensityUseCase(comfortViewRepository),
                        Dispatchers.IO,
                    ),
                )
                .get(ComfortViewModeViewModel::class.java)
        use(ComfortViewMainSwitchController::class.java).setViewModel(comfortViewViewModel)
        use(ComfortViewAmbientAdaptiveSwitchController::class.java)
            .setViewModel(comfortViewViewModel)
        use(ComfortViewIntensityController::class.java).setViewModel(comfortViewViewModel)
        lifecycleScope.launch {
            comfortViewViewModel.isComfortViewEnabled.collectLatest { updatePreferenceStates() }
        }
        lifecycleScope.launch {
            comfortViewViewModel.isAmbientAdaptationEnabled.collectLatest {
                updatePreferenceStates()
            }
        }
        lifecycleScope.launch {
            comfortViewViewModel.preferredIntensity.collectLatest { updatePreferenceStates() }
        }
    }

    override fun getPreferenceScreenResId(): Int = R.xml.comfort_filters_display_settings

    override fun getLogTag(): String = TAG

    companion object {
        private const val TAG = "ComfortFiltersFragment"

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER =
            object : BaseSearchIndexProvider(R.xml.comfort_filters_display_settings) {
                override fun isPageSearchEnabled(context: Context): Boolean =
                    context.isComfortViewAvailableInSettings()
            }
    }
}
