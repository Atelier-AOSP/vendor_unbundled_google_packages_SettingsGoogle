/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display.comfortfilters.ui

import android.app.Dialog
import android.app.settings.SettingsEnums
import android.hardware.display.ColorDisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.ViewModelProvider
import com.android.settings.R as AR
import com.android.settings.core.instrumentation.InstrumentedDialogFragment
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

class NightLightScheduleDialog : InstrumentedDialogFragment() {

    private lateinit var nightLightScheduleViewModel: NightLightScheduleViewModel

    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_UNKNOWN

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val titleView =
            LayoutInflater.from(requireContext())
                .inflate(R.layout.night_light_schedule_dialog_title, null)
        val bodyView =
            LayoutInflater.from(requireContext())
                .inflate(R.layout.night_light_schedule_dialog_body, null)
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
        nightLightScheduleViewModel =
            ViewModelProvider(
                    this,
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
        return AlertDialog.Builder(requireContext())
            .setCustomTitle(titleView)
            .setView(bodyView)
            .setNegativeButton(AR.string.cancel) { _, _ -> }
            .setPositiveButton(AR.string.done) { _, _ ->
                nightLightScheduleViewModel.applyChanges()
            }
            .create()
    }

    override fun onStart() {
        super.onStart()
        if (
            childFragmentManager.findFragmentById(R.id.night_light_schedule_fragment_container) ==
                null
        ) {
            childFragmentManager.commit {
                add(
                    R.id.night_light_schedule_fragment_container,
                    NightLightSchedulePreferenceFragment(),
                )
            }
        }
    }

    companion object {
        fun show(fragment: Fragment) {
            val dialog = NightLightScheduleDialog()
            dialog.setTargetFragment(fragment, 0)
            dialog.show(fragment.parentFragmentManager, "NightLightScheduleDialog")
        }
    }
}
