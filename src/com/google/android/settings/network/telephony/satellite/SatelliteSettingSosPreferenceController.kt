/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network.telephony.satellite

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.telephony.CarrierConfigManager.CARRIER_ROAMING_NTN_CONNECT_HYBRID
import android.telephony.CarrierConfigManager.CARRIER_ROAMING_NTN_CONNECT_MANUAL
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.network.SatelliteRepository
import com.android.settings.network.telephony.AbstractSubscriptionPreferenceController
import com.android.settings.network.telephony.satellite.SatelliteCarrierSettingUtils
import com.android.settings.overlay.FeatureFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Preference controller for the carrier Satellite SOS entry in mobile network settings. */
class SatelliteSettingSosPreferenceController(context: Context, key: String?) :
    AbstractSubscriptionPreferenceController(context, key) {

    private var satelliteRepository: SatelliteRepository = SatelliteRepository(context)
    private lateinit var preference: Preference

    override fun init(subId: Int) {
        super.init(subId)
        mSubId = subId
    }

    override fun getAvailabilityStatus(subId: Int): Int {
        return if (SubscriptionManager.isValidSubscriptionId(subId)) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }
    }

    override fun onViewCreated(viewLifecycleOwner: LifecycleOwner) {
        super.onViewCreated(viewLifecycleOwner)
        viewLifecycleOwner.lifecycleScope.launch {
            val repository =
                FeatureFactory.featureFactory.telephonyFeatureProvider.satelliteSettingsRepository
            val isSatelliteSosSupported =
                repository.isSatelliteAttachSupported(mSubId) &&
                    repository.isSatelliteSosSupported(mSubId)
            if (isSatelliteSosSupported) {
                val carrierRoamingNtnConnectedType = repository.getSatelliteNtnConnectType(mSubId)
                val isSatelliteEntitlementSupported =
                    repository.isSatelliteEntitlementSupported(mSubId)
                when (carrierRoamingNtnConnectedType) {
                    CARRIER_ROAMING_NTN_CONNECT_MANUAL -> {
                        preference.isVisible = actionManual()
                    }
                    CARRIER_ROAMING_NTN_CONNECT_HYBRID -> {
                        if (
                            !isSatelliteEntitlementSupported ||
                                !SatelliteCarrierSettingUtils.isSatelliteAccountEligible(
                                    mContext,
                                    mSubId,
                                )
                        ) {
                            preference.isVisible = actionManual()
                        }
                    }
                }
            } else {
                preference.isVisible = false
            }
        }
    }

    override fun displayPreference(screen: PreferenceScreen) {
        // Stock does not call super.displayPreference(screen).
        preference = screen.findPreference(preferenceKey)!!
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        super.handlePreferenceTreeClick(preference)
        if (preference.key != preferenceKey) {
            return false
        }
        val intent =
            Intent(ACTION_CARRIER_SOS_SETTINGS).apply {
                putExtra(SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX, mSubId)
            }
        try {
            (mContext as Activity).startActivityForResult(
                intent,
                REQUEST_CODE_FOR_CARRIER_SATELLITE_SOS,
            )
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No satellite sos Activity.")
        }
        return true
    }

    fun setSatelliteRepository(satelliteRepository: SatelliteRepository) {
        this.satelliteRepository = satelliteRepository
    }

    private suspend fun actionManual(): Boolean {
        if (
            satelliteRepository.requestIsSupportedFlow().first() &&
                satelliteRepository.carrierRoamingNtnAvailableServicesChangedFlow(mSubId).first()
        ) {
            satelliteRepository
                .isSatelliteAccessConfigurationForCurrentLocationFlow(mSubId)
                .collect { preference.isEnabled = it }
            return true
        }
        return false
    }

    companion object {
        private const val TAG = "SatelliteSettingSosPreferenceController"
        private const val ACTION_CARRIER_SOS_SETTINGS =
            "com.android.settings.action.CARRIER_SOS_SETTINGS"
        private const val REQUEST_CODE_FOR_CARRIER_SATELLITE_SOS = 10
    }
}
