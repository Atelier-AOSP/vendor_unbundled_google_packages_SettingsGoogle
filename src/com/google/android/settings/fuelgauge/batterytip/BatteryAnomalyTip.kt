/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip

import android.app.settings.SettingsEnums
import android.content.Context
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.annotation.VisibleForTesting
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.SettingsActivity
import com.android.settings.core.SubSettingLauncher
import com.android.settings.fuelgauge.BatteryOptimizeHistoricalLogEntry
import com.android.settings.fuelgauge.BatteryOptimizeUtils
import com.android.settings.fuelgauge.PowerBackgroundUsageDetail
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip
import com.android.settings.fuelgauge.batteryusage.BannerButtonInfo
import com.android.settings.fuelgauge.batteryusage.BatteryTipInfo
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyEvent
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider

/** Tip built from a battery tip anomaly that Turbo detected. */
class BatteryAnomalyTip : BatteryTip {

    @VisibleForTesting
    val metricsFeatureProvider: MetricsFeatureProvider = featureFactory.metricsFeatureProvider

    @VisibleForTesting val powerAnomalyEvent: PowerAnomalyEvent?

    constructor(parcel: Parcel) : super(parcel) {
        powerAnomalyEvent =
            parcel.readString()?.let {
                try {
                    PowerAnomalyEvent.parseFrom(Base64.decode(it, Base64.DEFAULT))
                } catch (e: Exception) {
                    Log.w(TAG, "failed to deserialize proto class", e)
                    null
                }
            }
    }

    constructor(
        @BatteryTip.StateType state: Int,
        powerAnomalyEvent: PowerAnomalyEvent?,
    ) : super(BatteryTip.TipType.BATTERY_ANOMALY, state, false /* showDialog */) {
        this.powerAnomalyEvent = powerAnomalyEvent
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        super.writeToParcel(dest, flags)
        dest.writeString(
            powerAnomalyEvent?.let { Base64.encodeToString(it.toByteArray(), Base64.DEFAULT) }
        )
    }

    override fun getTitle(context: Context?): CharSequence? =
        powerAnomalyEvent?.batteryTipInfo?.titleString

    override fun getSummary(context: Context?): CharSequence? =
        powerAnomalyEvent?.batteryTipInfo?.descriptionString

    override fun getIconId(): Int = R.drawable.ic_battery_tips_lightbulb

    // Required by the AOSP base class. Stock has no callers, so R8 stripped it; follow the
    // AOSP tips that copy the state.
    override fun updateState(tip: BatteryTip) {
        mState = tip.state
    }

    override fun log(context: Context?, metricsFeatureProvider: MetricsFeatureProvider?) {
        metricsFeatureProvider?.let {
            logBannerAction(
                it,
                SettingsEnums.ACTION_BATTERY_ANOMALY_TIP_SHOW,
                ANOMALY_KEY,
                getAnomalyLogValue(),
            )
        }
    }

    override fun updatePreference(preference: Preference?) {
        super.updatePreference(preference)
        val context = preference?.context
        if (context == null) {
            Log.e(TAG, "context or preference cannot be null")
            return
        }
        val bannerPreference = castToBannerMassagePreferenceSafely(preference)
        if (bannerPreference == null) {
            Log.e(TAG, "cast preference to CardPreference failed")
            return
        }
        if (powerAnomalyEvent == null || !powerAnomalyEvent.hasBatteryTipInfo()) {
            bannerPreference.isVisible = false
            return
        }
        val batteryTipInfo = powerAnomalyEvent.batteryTipInfo
        val anomalyLogValue = getAnomalyLogValue()
        bannerPreference.isSelectable = false
        if (batteryTipInfo.hasPositiveButton()) {
            val positiveButton = batteryTipInfo.positiveButton
            bannerPreference.setPositiveButtonText(positiveButton.text)
            bannerPreference.setPositiveButtonOnClickListener {
                convertToButtonClickListener(
                    context,
                    batteryTipInfo,
                    positiveButton,
                    metricsFeatureProvider,
                    anomalyLogValue,
                )
                bannerPreference.isVisible = false
            }
            bannerPreference.setPositiveButtonVisible(true)
        }
        if (batteryTipInfo.hasNegativeButton()) {
            val negativeButton = batteryTipInfo.negativeButton
            bannerPreference.setNegativeButtonText(negativeButton.text)
            bannerPreference.setNegativeButtonOnClickListener {
                convertToButtonClickListener(
                    context,
                    batteryTipInfo,
                    negativeButton,
                    metricsFeatureProvider,
                    anomalyLogValue,
                )
                bannerPreference.isVisible = false
            }
            bannerPreference.setNegativeButtonVisible(true)
        }
        if (batteryTipInfo.hideDismissButton) return
        bannerPreference.setDismissButtonVisible(true)
        bannerPreference.setDismissButtonOnClickListener {
            bannerPreference.isVisible = false
            logBannerAction(
                metricsFeatureProvider,
                SettingsEnums.ACTION_BATTERY_ANOMALY_TIP_DISMISS,
                ANOMALY_KEY,
                anomalyLogValue,
            )
        }
    }

    /** Packs the app uid and the anomaly key into one logged value. */
    fun getAnomalyLogValue(): Int {
        val uid = powerAnomalyEvent?.batteryTipInfo?.uid ?: 0
        val key = powerAnomalyEvent?.key?.number ?: 0
        return uid * 100 + key
    }

    companion object {
        private const val TAG = "BatteryAnomalyTip"

        @VisibleForTesting const val ANOMALY_KEY = "anomaly_key"

        @JvmField
        val CREATOR =
            object : Parcelable.Creator<BatteryAnomalyTip> {
                override fun createFromParcel(parcel: Parcel) = BatteryAnomalyTip(parcel)

                override fun newArray(size: Int) = arrayOfNulls<BatteryAnomalyTip>(size)
            }

        private fun updateBatteryOptimizationMode(
            context: Context,
            uid: Int,
            packageName: String,
            mode: Int,
        ): Boolean {
            val batteryOptimizeUtils = BatteryOptimizeUtils(context, uid, packageName)
            batteryOptimizeUtils.setAppUsageState(
                mode,
                BatteryOptimizeHistoricalLogEntry.Action.BATTERY_TIP_APPLY,
                /* forceMode= */ true,
            )
            return batteryOptimizeUtils.appOptimizationMode == mode
        }

        private fun logBannerAction(
            metricsFeatureProvider: MetricsFeatureProvider,
            action: Int,
            key: String,
            value: Int,
        ) {
            metricsFeatureProvider.action(
                SettingsEnums.FUELGAUGE_POWER_USAGE_SUMMARY_V2,
                action,
                SettingsEnums.FUELGAUGE_POWER_USAGE_SUMMARY_V2,
                key,
                value,
            )
        }

        private fun handleUpdateOptimizationMode(
            context: Context,
            batteryTipInfo: BatteryTipInfo,
            bannerButtonInfo: BannerButtonInfo,
            metricsFeatureProvider: MetricsFeatureProvider,
            anomalyLogValue: Int,
        ) {
            if (!batteryTipInfo.hasUid() || !batteryTipInfo.hasPackageName()) return
            val updated =
                updateBatteryOptimizationMode(
                    context,
                    batteryTipInfo.uid,
                    batteryTipInfo.packageName,
                    BatteryOptimizeUtils.MODE_OPTIMIZED,
                )
            logBannerAction(
                metricsFeatureProvider,
                SettingsEnums.ACTION_BATTERY_ANOMALY_TIP_UPDATE_OPTIMIZATION_MODE,
                ANOMALY_KEY,
                if (updated) anomalyLogValue else -anomalyLogValue,
            )
            val feedback = bannerButtonInfo.updateOptimizationMode.feedbackString
            if (updated && !feedback.isNullOrEmpty()) {
                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            }
        }

        private fun launchSubSettings(
            context: Context,
            batteryTipInfo: BatteryTipInfo,
            bannerButtonInfo: BannerButtonInfo,
            metricsFeatureProvider: MetricsFeatureProvider,
            anomalyLogValue: Int,
        ) {
            if (!bannerButtonInfo.hasViewSettings()) return
            val viewSettings = bannerButtonInfo.viewSettings
            val arguments = Bundle()
            if (batteryTipInfo.hasUid() && batteryTipInfo.hasPackageName()) {
                arguments.putString(
                    PowerBackgroundUsageDetail.EXTRA_PACKAGE_NAME,
                    batteryTipInfo.packageName,
                )
                arguments.putInt(PowerBackgroundUsageDetail.EXTRA_UID, batteryTipInfo.uid)
                arguments.putString(
                    PowerBackgroundUsageDetail.EXTRA_LAUNCH_SOURCE,
                    PowerBackgroundUsageDetail.LaunchSourceType.BATTERY_TIP.name,
                )
            }
            if (viewSettings.hasSourceHighlightKey()) {
                arguments.putString(
                    SettingsActivity.EXTRA_FRAGMENT_ARG_KEY,
                    viewSettings.sourceHighlightKey,
                )
            }
            if (viewSettings.hasHintPrefKey() && viewSettings.hasHintText()) {
                arguments.putString(
                    PowerBackgroundUsageDetail.EXTRA_HINT_PREF_KEY,
                    viewSettings.hintPrefKey,
                )
                arguments.putString(
                    PowerBackgroundUsageDetail.EXTRA_HINT_TEXT,
                    viewSettings.hintText,
                )
            }
            SubSettingLauncher(context)
                .setDestination(viewSettings.settingsDestination)
                .setArguments(arguments)
                .setSourceMetricsCategory(viewSettings.sourceMetricsCategory)
                .launch()
            logBannerAction(
                metricsFeatureProvider,
                SettingsEnums.ACTION_BATTERY_ANOMALY_TIP_VIEW_SETTINGS,
                ANOMALY_KEY,
                anomalyLogValue,
            )
        }

        fun convertToButtonClickListener(
            context: Context,
            batteryTipInfo: BatteryTipInfo,
            bannerButtonInfo: BannerButtonInfo,
            metricsFeatureProvider: MetricsFeatureProvider,
            anomalyLogValue: Int,
        ) {
            when (bannerButtonInfo.actionInfoCase) {
                BannerButtonInfo.ActionInfoCase.UPDATE_OPTIMIZATION_MODE ->
                    handleUpdateOptimizationMode(
                        context,
                        batteryTipInfo,
                        bannerButtonInfo,
                        metricsFeatureProvider,
                        anomalyLogValue,
                    )
                BannerButtonInfo.ActionInfoCase.VIEW_SETTINGS ->
                    launchSubSettings(
                        context,
                        batteryTipInfo,
                        bannerButtonInfo,
                        metricsFeatureProvider,
                        anomalyLogValue,
                    )
                BannerButtonInfo.ActionInfoCase.ACTIONINFO_NOT_SET -> {}
            }
        }
    }
}
