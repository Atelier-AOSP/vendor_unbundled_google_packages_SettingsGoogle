/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.overlay

import android.app.AppGlobals
import android.content.Context
import com.android.settings.R
import com.android.settings.overlay.SurveyFeatureProvider
import com.android.settingslib.spaprivileged.framework.common.devicePolicyManager
import com.google.android.settings.accessibility.AccessibilityFeedbackFeatureProviderGoogleImpl
import com.google.android.settings.accessibility.AccessibilityPageIdFeatureProviderGoogleImpl
import com.google.android.settings.accessibility.AccessibilitySearchFeatureProviderGoogleImpl
import com.google.android.settings.accounts.AccountFeatureProviderGoogleImpl
import com.google.android.settings.applications.ApplicationFeatureProviderGoogleImpl
import com.google.android.settings.biometrics.BiometricsFeatureProviderGoogleImpl
import com.google.android.settings.biometrics.face.FaceFeatureProviderGoogleImpl
import com.google.android.settings.biometrics.fingerprint.FingerprintFeatureProviderGoogleImpl
import com.google.android.settings.bluetooth.BluetoothFeatureProviderGoogleImpl
import com.google.android.settings.connecteddevice.audiosharing.AudioSharingFeatureProviderGoogleImpl
import com.google.android.settings.connecteddevice.dock.DockUpdaterFeatureProviderGoogleImpl
import com.google.android.settings.connecteddevice.fastpair.FastPairFeatureProviderGoogleImpl
import com.google.android.settings.connecteddevice.threadnetwork.ThreadNetworkFeatureProviderGoogleImpl
import com.google.android.settings.core.instrumentation.SettingsGoogleMetricsFeatureProvider
import com.google.android.settings.dashboard.suggestions.SuggestionFeatureProviderGoogleImpl
import com.google.android.settings.display.DisplayFeatureProviderGoogleImpl
import com.google.android.settings.experiments.PhenotypeProxy
import com.google.android.settings.fuelgauge.BatterySettingsFeatureProviderGoogleImpl
import com.google.android.settings.fuelgauge.BatteryStatusFeatureProviderGoogleImpl
import com.google.android.settings.fuelgauge.PowerUsageFeatureProviderGoogleImpl
import com.google.android.settings.i18n.RegionalCustomizationProviderGoogleImpl
import com.google.android.settings.notification.syncacrossdevices.SyncAcrossDevicesFeatureProviderGoogleImpl
import com.google.android.settings.onboarding.OnboardingProviderGoogleImpl
import com.google.android.settings.password.LockSettingsFeatureProviderGoogleImpl
import com.google.android.settings.privatespace.PrivateSpaceLoginFeatureProviderGoogleImpl
import com.google.android.settings.search.SearchFeatureProviderGoogleImpl
import com.google.android.settings.support.SupportFeatureProviderImpl
import com.google.android.settings.survey.SurveyFeatureProviderImpl
import com.google.android.settings.vpn2.AdvancedVpnFeatureProviderGoogleImpl
import com.google.android.settings.wifi.WifiTrackerLibProviderGoogleImpl
import com.google.android.settings.wifi.factory.WifiFeatureProviderGoogleImpl

abstract class FeatureFactoryImpl : com.android.settings.overlay.FeatureFactoryImpl() {

    override val applicationFeatureProvider by lazy {
        ApplicationFeatureProviderGoogleImpl(
            appContext,
            appContext.packageManager,
            AppGlobals.getPackageManager(),
            appContext.devicePolicyManager,
        )
    }

    override val metricsFeatureProvider by lazy { SettingsGoogleMetricsFeatureProvider() }

    override val powerUsageFeatureProvider by lazy {
        PowerUsageFeatureProviderGoogleImpl(appContext)
    }

    override val batteryStatusFeatureProvider by lazy {
        BatteryStatusFeatureProviderGoogleImpl(appContext)
    }

    override val batterySettingsFeatureProvider by lazy {
        BatterySettingsFeatureProviderGoogleImpl()
    }

    override val dockUpdaterFeatureProvider by lazy { DockUpdaterFeatureProviderGoogleImpl() }

    override val searchFeatureProvider = SearchFeatureProviderGoogleImpl

    override val suggestionFeatureProvider by lazy { SuggestionFeatureProviderGoogleImpl() }

    override val accountFeatureProvider by lazy { AccountFeatureProviderGoogleImpl() }

    override val bluetoothFeatureProvider by lazy { BluetoothFeatureProviderGoogleImpl() }

    override val accessibilityFeedbackFeatureProvider by lazy {
        AccessibilityFeedbackFeatureProviderGoogleImpl()
    }

    override val accessibilitySearchFeatureProvider by lazy {
        AccessibilitySearchFeatureProviderGoogleImpl()
    }

    override val accessibilityPageIdFeatureProvider by lazy {
        AccessibilityPageIdFeatureProviderGoogleImpl()
    }

    override val advancedVpnFeatureProvider by lazy { AdvancedVpnFeatureProviderGoogleImpl() }

    override val wifiFeatureProvider by lazy { WifiFeatureProviderGoogleImpl(appContext) }

    override val wifiTrackerLibProvider by lazy { WifiTrackerLibProviderGoogleImpl() }

    override val fastPairFeatureProvider by lazy { FastPairFeatureProviderGoogleImpl() }

    override val privateSpaceLoginFeatureProvider by lazy {
        PrivateSpaceLoginFeatureProviderGoogleImpl()
    }

    override val biometricsFeatureProvider by lazy {
        BiometricsFeatureProviderGoogleImpl(appContext)
    }

    override val faceFeatureProvider by lazy { FaceFeatureProviderGoogleImpl() }

    override val fingerprintFeatureProvider by lazy { FingerprintFeatureProviderGoogleImpl() }

    override val displayFeatureProvider by lazy { DisplayFeatureProviderGoogleImpl() }

    override val regionalCustomizationFeatureProvider by lazy {
        RegionalCustomizationProviderGoogleImpl()
    }

    override val audioSharingFeatureProvider by lazy { AudioSharingFeatureProviderGoogleImpl() }

    override val threadNetworkFeatureProvider by lazy { ThreadNetworkFeatureProviderGoogleImpl() }

    override val lockSettingsFeatureProvider by lazy { LockSettingsFeatureProviderGoogleImpl() }

    override val syncAcrossDevicesFeatureProvider by lazy {
        SyncAcrossDevicesFeatureProviderGoogleImpl()
    }

    override val onboardingFeatureProvider by lazy { OnboardingProviderGoogleImpl() }

    override val supportFeatureProvider by lazy { SupportFeatureProviderImpl() }

    private val surveyFeatureProvider by lazy { SurveyFeatureProviderImpl(appContext) }

    override fun getSurveyFeatureProvider(context: Context): SurveyFeatureProvider? =
        if (
            PhenotypeProxy.getBooleanFlagByPackageAndKey(
                context,
                context.getString(R.string.config_settingsintelligence_package_name),
                "HatsConfig__is_enabled",
                false,
            )
        ) {
            surveyFeatureProvider
        } else {
            null
        }
}
