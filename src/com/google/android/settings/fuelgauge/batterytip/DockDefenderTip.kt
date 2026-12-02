/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterytip

import android.app.Activity
import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.Parcel
import android.os.Parcelable
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.preference.Preference
import com.android.settings.R as AR
import com.android.settings.Utils
import com.android.settings.fuelgauge.BatteryUtils
import com.android.settings.fuelgauge.BatteryUtils.DockDefenderMode
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip
import com.android.settings.overlay.FeatureFactory.Companion.featureFactory
import com.android.settingslib.HelpUtils
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider
import com.google.android.settings.R
import kotlin.properties.Delegates

/** Tip about charging being held at 90% while Pixel Tablet is docked. */
class DockDefenderTip : BatteryTip {

    var mode: Int by Delegates.notNull()
        private set

    constructor(parcel: Parcel) : super(parcel) {
        mode = parcel.readInt()
    }

    constructor(
        @BatteryTip.StateType state: Int,
        @DockDefenderMode mode: Int,
    ) : super(BatteryTip.TipType.DOCK_DEFENDER, state, false /* showDialog */) {
        this.mode = mode
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        super.writeToParcel(dest, flags)
        dest.writeInt(mode)
    }

    override fun getTitle(context: Context?): CharSequence? {
        val title =
            when (mode) {
                DockDefenderMode.FUTURE_BYPASS ->
                    R.string.battery_tip_dock_defender_future_bypass_title
                DockDefenderMode.ACTIVE -> R.string.battery_tip_dock_defender_active_title
                DockDefenderMode.TEMPORARILY_BYPASSED ->
                    R.string.battery_tip_dock_defender_temporarily_bypass_title
                else -> null
            }
        return title?.let { context?.getString(it) }
    }

    override fun getSummary(context: Context?): CharSequence? {
        val summary =
            when (mode) {
                DockDefenderMode.FUTURE_BYPASS ->
                    R.string.battery_tip_dock_defender_future_bypass_summary
                DockDefenderMode.ACTIVE -> R.string.battery_tip_dock_defender_active_summary
                DockDefenderMode.TEMPORARILY_BYPASSED ->
                    R.string.battery_tip_dock_defender_temporarily_bypass_summary
                else -> null
            }
        return summary?.let { context?.getString(it) }
    }

    override fun getIconId(): Int =
        when (mode) {
            DockDefenderMode.FUTURE_BYPASS -> R.drawable.ic_battery_defender_tip_thunder
            DockDefenderMode.ACTIVE ->
                com.android.settings.R.drawable.ic_battery_defender_tip_shield
            else -> R.drawable.ic_battery_defender_tip_thunder
        }

    // Required by the AOSP base class. Stock has no callers, so R8 stripped it; follow the
    // AOSP tips that copy the state.
    override fun updateState(tip: BatteryTip) {
        mState = tip.state
    }

    override fun log(context: Context?, metricsFeatureProvider: MetricsFeatureProvider?) {
        metricsFeatureProvider?.action(context, SettingsEnums.ACTION_DOCK_DEFENDER_TIP, state)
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
        bannerPreference.isSelectable = false
        when (mode) {
            DockDefenderMode.FUTURE_BYPASS,
            DockDefenderMode.ACTIVE -> {
                bannerPreference.setPositiveButtonText(
                    context.getString(R.string.battery_tip_dock_defender_button_override)
                )
                bannerPreference.setPositiveButtonOnClickListener {
                    getResumeChargingClickListener(context, preference)
                }
                bannerPreference.setPositiveButtonVisible(true)
            }
            DockDefenderMode.TEMPORARILY_BYPASSED ->
                bannerPreference.setPositiveButtonVisible(false)
            DockDefenderMode.DISABLED -> bannerPreference.isVisible = false
        }
        bannerPreference.setNegativeButtonText(
            Utils.createAccessibleSequence(
                context.getString(R.string.battery_tip_dock_defender_button_learn_more),
                context.getString(
                    com.android.settings.R.string
                        .battery_tip_limited_temporarily_sec_button_content_description
                ),
            )
        )
        bannerPreference.setNegativeButtonOnClickListener {
            ActivityCompat.startActivityForResult(
                preference.context as Activity,
                HelpUtils.getHelpIntent(
                    context,
                    context.getString(AR.string.help_url_dock_defender),
                    "",
                ),
                /* requestCode= */ 0,
                /* options= */ null,
            )
        }
        bannerPreference.setNegativeButtonVisible(true)
    }

    private fun getResumeChargingClickListener(context: Context, preference: Preference) {
        resumeCharging(context)
        mode = DockDefenderMode.TEMPORARILY_BYPASSED
        context.sendBroadcast(
            Intent()
                .setAction(BatteryUtils.BYPASS_DOCK_DEFENDER_ACTION)
                .setPackage(context.packageName)
                .setFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY or Intent.FLAG_RECEIVER_FOREGROUND)
        )
        updatePreference(preference)
    }

    private fun resumeCharging(context: Context?) {
        val intent = featureFactory.powerUsageFeatureProvider.getResumeChargeIntent(true)
        if (intent != null && context != null) {
            context.sendBroadcast(intent)
        }
        Log.i(TAG, "broadcast resume charging intent=$intent")
    }

    companion object {
        private const val TAG = "DockDefenderTip"

        @JvmField
        val CREATOR =
            object : Parcelable.Creator<DockDefenderTip> {
                override fun createFromParcel(parcel: Parcel) = DockDefenderTip(parcel)

                override fun newArray(size: Int) = arrayOfNulls<DockDefenderTip>(size)
            }
    }
}
