/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.wifi.details

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.troubleshooting.TroubleshootingServiceConnection
import com.android.settings.troubleshooting.TroubleshootingUtils
import com.android.settings.wifi.details.AbstractWifiNetworkDetailsUiController
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.ISSUE_SUBJECT_IS_WIFI
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.KEY_CLASS_NAME
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.KEY_DESCRIPTION
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.KEY_NAME_OF_BTN_POSITIVE
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.KEY_PACKAGE_NAME
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.KEY_TITLE
import com.android.settingslib.interfaces.troubleshooting.ITroubleshootingInfoProviderService.RESULT_SUCCESS
import com.android.settingslib.widget.BannerMessagePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shows the troubleshooting banner or entry that the troubleshooting service provides for the Wi-Fi
 * network on its details page.
 */
class WifiTroubleshootingPreferenceController(context: Context, preferenceKey: String) :
    AbstractWifiNetworkDetailsUiController(context, preferenceKey), DefaultLifecycleObserver {

    private var screen: PreferenceScreen? = null
    private var bannerPreference: BannerMessagePreference? = null
    private var troubleshootingPreference: Preference? = null

    // The service answers SUCCESS when it has a troubleshooting entry for the network and
    // anything else when the banner applies.
    private val resultReceiver =
        object : ResultReceiver(Handler(Looper.getMainLooper())) {
            override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                val uiInfo = serviceConnection.diagnosticUiInfos[ISSUE_SUBJECT_IS_WIFI]
                if (uiInfo == null || uiInfo.isEmpty) return
                val entry = screen?.findPreference<Preference>(KEY_TROUBLESHOOTING_PREFERENCE)
                val banner = screen?.findPreference<Preference>(preferenceKey)
                Log.d(TAG, "resultCode : $resultCode")
                val showEntry = resultCode == RESULT_SUCCESS
                entry?.isVisible = showEntry
                banner?.isVisible = !showEntry
            }
        }

    private var serviceConnection: TroubleshootingServiceConnection =
        TroubleshootingServiceConnection(mapOf(ISSUE_SUBJECT_IS_WIFI to resultReceiver)).apply {
            serviceConnectionListener =
                TroubleshootingServiceConnection.ServiceConnectionListener { isConnected ->
                    Log.i(TAG, "isConnected: $isConnected")
                    if (!isConnected) return@ServiceConnectionListener
                    val uiInfo =
                        diagnosticUiInfos[ISSUE_SUBJECT_IS_WIFI] ?: return@ServiceConnectionListener
                    wifiNetworkDetailsFragment?.lifecycleScope?.launch(Dispatchers.Main) {
                        updateTroubleshootingPreference(uiInfo)
                        updateBanner(uiInfo)
                    }
                }
        }

    override fun getAvailabilityStatus() = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
        bannerPreference = screen.findPreference(preferenceKey)
        troubleshootingPreference = screen.findPreference(KEY_TROUBLESHOOTING_PREFERENCE)
    }

    override fun onResume(owner: LifecycleOwner) {
        bannerPreference?.isVisible = false
        troubleshootingPreference?.isVisible = false
        owner.lifecycleScope.launch(Dispatchers.IO) { serviceConnection.bindService(mContext) }
    }

    override fun onPause(owner: LifecycleOwner) {
        super.onPause(owner)
        owner.lifecycleScope.launch(Dispatchers.IO) { serviceConnection.unbindService(mContext) }
    }

    fun updateTroubleshootingPreference(bundle: Bundle) {
        // Stock joins these checks with &&, so it returns only when all of them hold.
        if (
            bundle.isEmpty &&
                screen == null &&
                wifiEntry == null &&
                wifiNetworkDetailsFragment == null
        ) {
            return
        }
        troubleshootingPreference?.apply {
            key = KEY_TROUBLESHOOTING_PREFERENCE
            title = bundle.getString(EXTRA_PREFERENCE_TITLE, "")
            summary = bundle.getString(EXTRA_PREFERENCE_SUMMARY, "")
        }
        val packageName = bundle.getString(KEY_PACKAGE_NAME, "")
        val className = bundle.getString(KEY_CLASS_NAME, "")
        val action = bundle.getString(EXTRA_PREFERENCE_ACTION, "")
        // Kept from stock: the template prints the preference followed by ".title"/".summary".
        Log.d(
            TAG,
            "updateTroubleshootingPreference - title name: $troubleshootingPreference.title, " +
                "description name: $troubleshootingPreference.summary, action: $action",
        )
        troubleshootingPreference?.setOnPreferenceClickListener {
            val activity = wifiNetworkDetailsFragment?.activity
            val ssid = wifiEntry?.ssid
            val networkId = wifiEntry?.wifiConfiguration?.networkId
            Log.d(
                TAG,
                "preference click - package name: $packageName, class name: $className, " +
                    "action: $action",
            )
            if (activity != null && ssid != null && networkId != null) {
                TroubleshootingUtils.startWifiTroubleShootingActivity(
                    activity,
                    packageName,
                    className,
                    action,
                    ssid,
                    networkId,
                )
            }
            true
        }
    }

    fun updateBanner(bundle: Bundle) {
        val bannerTitle = bundle.getString(KEY_TITLE, "")
        val bannerSummary = bundle.getString(KEY_DESCRIPTION, "")
        val positiveButtonText = bundle.getString(KEY_NAME_OF_BTN_POSITIVE, "")
        Log.d(TAG, "updateBanner - title name: $bannerTitle, description name: $bannerSummary, ")
        bannerPreference?.apply {
            setTitle(bannerTitle)
            setSummary(bannerSummary)
            setPositiveButtonText(positiveButtonText)
            setPositiveButtonOnClickListener {
                val activity = wifiNetworkDetailsFragment?.activity
                val ssid = wifiEntry?.ssid
                val networkId = wifiEntry?.wifiConfiguration?.networkId
                Log.d(TAG, "bundle: $bundle, ssid: $ssid, networkId: $networkId")
                if (activity != null && ssid != null && networkId != null) {
                    TroubleshootingUtils.startWifiTroubleShootingActivity(
                        activity,
                        bundle,
                        ssid,
                        networkId,
                    )
                }
            }
            setPositiveButtonVisible(true)
        }
    }

    companion object {
        const val TAG = "WifiTroubleshootingPreferenceController"
        const val KEY_TROUBLESHOOTING_PREFERENCE = "key_troubleshooting_preference"
        const val EXTRA_PREFERENCE_TITLE = "title_of_extra_preference"
        const val EXTRA_PREFERENCE_SUMMARY = "summary_of_extra_preference"
        const val EXTRA_PREFERENCE_ACTION = "action_of_extra_preference"
    }
}
