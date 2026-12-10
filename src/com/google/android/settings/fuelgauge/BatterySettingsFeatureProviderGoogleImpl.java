/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.fuelgauge.BatteryInfo;
import com.android.settings.fuelgauge.BatterySettingsFeatureProviderImpl;
import com.android.settings.fuelgauge.batterytip.BatteryTipPolicy;
import com.android.settings.fuelgauge.batterytip.tips.BatteryTip;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.utils.AnnotationSpan;
import com.android.settingslib.HelpUtils;
import com.android.settingslib.utils.PowerUtil;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;
import com.google.android.settings.fuelgauge.batterytip.BatteryAnomalyDetector;
import com.google.android.settings.fuelgauge.batterytip.BatteryHealthDetector;
import com.google.android.settings.fuelgauge.batterytip.BatteryReplacementDetector;
import com.google.android.settings.fuelgauge.batterytip.DockDefenderDetector;
import com.google.android.settings.fuelgauge.batterytip.LowBatteryDetector;

import java.util.List;
import java.util.Optional;

public class BatterySettingsFeatureProviderGoogleImpl extends BatterySettingsFeatureProviderImpl {
    private static final String TAG = "BatterySettingsFeatureProviderGoogleImpl";
    static final String BODEGA_ENABLED_TIMESTAMP_MS_KEY = "bodega_enabled_timestamp_ms";
    static final long BODEGA_TTF_SUPPRESSION_DELAY_DEFAULT_MS = DateUtils.MINUTE_IN_MILLIS;
    static final String BODEGA_TTF_SUPPRESSION_DELAY_MS_KEY = "bodega_ttf_suppression_delay_ms";
    static final int CHARGE_LIMIT_PERCENTAGE = 80;
    static final int CHARGE_OPTIMIZATION_CHARGE_LIMIT = 1;
    static final int CHARGE_OPTIMIZATION_OFF = 0;
    // 2020-12-01 00:00 UTC; earlier first use dates are unset or invalid.
    static final long DEFAULT_FIRST_USE_DATE_MS = 1606780800000L;
    static final String EU_SKU = "EMA";
    static final String SKU_KEY = "ro.boot.warranty.sku";

    Optional<Boolean> mBatteryInfoEnabled = Optional.empty();
    Optional<Boolean> mBatteryHealthEnabled = Optional.empty();
    Optional<Boolean> mBatteryHealthTipEnabled = Optional.empty();

    @Override
    @Nullable
    public CharSequence getBatteryStatusLabel(
            @NonNull Context context, @NonNull BatteryInfo batteryInfo) {
        if (!isBatteryChargingEnabled(context)) {
            return null;
        }
        long timeToFullMs = getTimeToFullMs(context);
        if (timeToFullMs <= 0) {
            return context.getString(R.string.charging_string_battery_charging);
        }
        return context.getString(
                R.string.charging_string_battery_charging_with_time,
                getTargetTime(context, timeToFullMs));
    }

    @Override
    @Nullable
    public CharSequence getBatteryStatusShortLabel(
            @NonNull Context context, @NonNull BatteryInfo batteryInfo) {
        if (!isBatteryChargingEnabled(context)) {
            return null;
        }
        long timeToFullMs = getTimeToFullMs(context);
        if (timeToFullMs <= 0) {
            return context.getString(
                    R.string.charging_string_battery_charging_summary,
                    batteryInfo.batteryPercentString);
        }
        return context.getString(
                R.string.charging_string_battery_charging_summary_with_time,
                batteryInfo.batteryPercentString,
                getTargetTime(context, timeToFullMs));
    }

    @Override
    @Nullable
    public Uri getBatteryStatusUri() {
        return Settings.Global.getUriFor("bodega_enabled");
    }

    private boolean isBatteryChargingTTFSuppressed(Context context) {
        long enabledTimestampMs =
                Settings.Global.getLong(
                        context.getContentResolver(), BODEGA_ENABLED_TIMESTAMP_MS_KEY, 0L);
        if (enabledTimestampMs <= 0) {
            return false;
        }
        long delayMs =
                Settings.Global.getLong(
                        context.getContentResolver(),
                        BODEGA_TTF_SUPPRESSION_DELAY_MS_KEY,
                        BODEGA_TTF_SUPPRESSION_DELAY_DEFAULT_MS);
        long elapsedMs = System.currentTimeMillis() - enabledTimestampMs;
        boolean suppressed = elapsedMs >= 0 && elapsedMs < delayMs;
        if (suppressed) {
            Log.d(
                    TAG,
                    "Battery charging TTF is suppressed (elapsed: "
                            + elapsedMs
                            + " ms, delay: "
                            + delayMs
                            + " ms)");
        }
        return suppressed;
    }

    private boolean isBatteryChargingEnabled(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), "bodega_enabled", 0) == 1;
    }

    private long getTimeToFullMs(Context context) {
        if (isBatteryChargingTTFSuppressed(context)) {
            return -1L;
        }
        return Settings.Global.getLong(context.getContentResolver(), "time_to_full_millis", -1L);
    }

    private String getTargetTime(Context context, long timeToFullMs) {
        return PowerUtil.getTargetTimeShortString(
                context, timeToFullMs, System.currentTimeMillis());
    }

    @Override
    public boolean isManufactureDateAvailable(Context context, long manufactureDateMs) {
        return manufactureDateMs > 0;
    }

    @Override
    public boolean isFirstUseDateAvailable(Context context, long firstUseDateMs) {
        return (context.getResources().getBoolean(R.bool.config_battery_first_use_date_enabled)
                        || Build.IS_DEBUGGABLE)
                && firstUseDateMs > DEFAULT_FIRST_USE_DATE_MS;
    }

    @Override
    public boolean isBatteryInfoEnabled(Context context) {
        if (mBatteryInfoEnabled.isEmpty()) {
            mBatteryInfoEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    context, "BatteryHi__is_battery_info_enabled"));
        }
        Log.d(TAG, "isBatteryInfoEnabled = " + mBatteryInfoEnabled);
        return mBatteryInfoEnabled.get();
    }

    @Override
    public void addBatteryTipDetector(
            Context context,
            List<BatteryTip> batteryTips,
            BatteryInfo batteryInfo,
            BatteryTipPolicy batteryTipPolicy) {
        if (Utils.isPixelTabletDevice(context)) {
            batteryTips.add(new DockDefenderDetector(context, batteryInfo).detect());
        }
        if (isBatteryHealthEnabled(context) && isBatteryHealthTipEnabled(context)) {
            batteryTips.add(new BatteryHealthDetector(context).detect());
        }
        if (Utils.isBarrelRequiredDevice(context)) {
            batteryTips.add(new BatteryReplacementDetector(context).detect());
        }
        batteryTips.add(new LowBatteryDetector(context, batteryTipPolicy, batteryInfo).detect());
        batteryTips.add(new BatteryAnomalyDetector(context).detect());
    }

    @Override
    @Nullable
    public CharSequence getWirelessChargingLabel(
            @NonNull Context context, @NonNull BatteryInfo info) {
        if (!shouldApplyLotX()) {
            return null;
        }
        return TextUtils.concat(getWirelessChargingLabelPrefix(context, info), getLinkify(context));
    }

    @Override
    @Nullable
    public CharSequence getWirelessChargingContentDescription(
            @NonNull Context context, @NonNull BatteryInfo info) {
        if (!shouldApplyLotX()) {
            return null;
        }
        return TextUtils.concat(
                getWirelessChargingLabelPrefix(context, info),
                context.getString(R.string.wireless_charging_learn_more_description));
    }

    @Override
    @Nullable
    public CharSequence getWirelessChargingRemainingLabel(
            @NonNull Context context, long remainingTimeMs, long currentTimeMs) {
        if (!shouldApplyLotX()) {
            return null;
        }
        return context.getString(
                com.android.settingslib.R.string.power_remaining_fast_charging_duration_only_v2,
                PowerUtil.getTargetTimeShortString(context, remainingTimeMs, currentTimeMs));
    }

    @Override
    public boolean isChargingOptimizationMode(@NonNull Context context, boolean isLongLife) {
        return isLongLife
                && Settings.Secure.getInt(
                                context.getContentResolver(),
                                "charge_optimization_mode",
                                CHARGE_OPTIMIZATION_OFF)
                        == CHARGE_OPTIMIZATION_CHARGE_LIMIT;
    }

    @Override
    @Nullable
    public CharSequence getChargingOptimizationRemainingLabel(
            @NonNull Context context,
            int batteryLevel,
            int pluggedStatus,
            long chargeRemainingTimeMs,
            long currentTimeMs) {
        boolean isLotXWireless =
                pluggedStatus == BatteryManager.BATTERY_PLUGGED_WIRELESS && shouldApplyLotX();
        if (batteryLevel >= CHARGE_LIMIT_PERCENTAGE) {
            if (isLotXWireless) {
                return TextUtils.concat(
                        context.getString(
                                R.string
                                        .charging_optimization_wireless_reach_limit_remaining_time_label),
                        getLinkify(context));
            }
            return context.getString(
                    R.string.charging_optimization_reach_limit_remaining_time_label);
        }
        if (chargeRemainingTimeMs <= 0) {
            return null;
        }
        String targetTimeShortString =
                PowerUtil.getTargetTimeShortString(context, chargeRemainingTimeMs, currentTimeMs);
        if (isLotXWireless) {
            return TextUtils.concat(
                    context.getString(
                            R.string.charging_optimization_wireless_remaining_time_label,
                            targetTimeShortString),
                    getLinkify(context));
        }
        return context.getString(
                R.string.charging_optimization_remaining_time_label, targetTimeShortString);
    }

    @Override
    @Nullable
    public CharSequence getChargingOptimizationChargeLabel(
            @NonNull Context context,
            int batteryLevel,
            String batteryPercentageString,
            long chargeRemainingTimeMs,
            long currentTimeMs) {
        if (batteryLevel >= CHARGE_LIMIT_PERCENTAGE) {
            return context.getString(
                    R.string.charging_optimization_reach_limit_charge_label,
                    batteryPercentageString);
        }
        if (chargeRemainingTimeMs > 0) {
            return context.getString(
                    R.string.charging_optimization_charge_label,
                    batteryPercentageString,
                    PowerUtil.getTargetTimeShortString(
                            context, chargeRemainingTimeMs, currentTimeMs));
        }
        return null;
    }

    @Override
    public boolean isForceFullCharge(@NonNull Context context) {
        BatteryManager batteryManager = context.getSystemService(BatteryManager.class);
        if (batteryManager == null) {
            return false;
        }
        int chargingPolicy =
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGING_POLICY);
        Log.d(TAG, "charging policy = " + chargingPolicy);
        return chargingPolicy == BatteryManager.CHARGING_POLICY_FORCE_FULL_CHARGE;
    }

    @Override
    @Nullable
    public CharSequence getForceFullChargeLabel(@NonNull Context context) {
        return context.getString(R.string.charging_optimization_bypass_limit_remaining_time_label);
    }

    boolean isBatteryHealthEnabled(Context context) {
        if (mBatteryHealthEnabled.isEmpty()) {
            mBatteryHealthEnabled =
                    Optional.of(getSettingsIntelligenceFlag(context, "BatteryHi__is_enabled"));
        }
        Log.d(TAG, "isBatteryHealthEnabled = " + mBatteryHealthEnabled);
        return mBatteryHealthEnabled.get();
    }

    boolean isBatteryHealthTipEnabled(Context context) {
        if (mBatteryHealthTipEnabled.isEmpty()) {
            mBatteryHealthTipEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    context, "BatteryHi__is_battery_tip_enabled"));
        }
        Log.d(TAG, "isBatteryHealthTipEnabled = " + mBatteryHealthTipEnabled);
        return mBatteryHealthTipEnabled.get();
    }

    private static boolean getSettingsIntelligenceFlag(Context context, String key) {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                context,
                context.getString(
                        com.android.settings.R.string.config_settingsintelligence_package_name),
                key,
                false);
    }

    private static boolean shouldApplyLotX() {
        return SystemProperties.getBoolean("charging_string.apply_lotx", false)
                && TextUtils.equals(SystemProperties.get(SKU_KEY), EU_SKU);
    }

    private static CharSequence getWirelessChargingLabelPrefix(
            Context context, BatteryInfo batteryInfo) {
        CharSequence remainingLabel = batteryInfo.remainingLabel;
        if (remainingLabel == null) {
            return context.getString(R.string.wireless_charging_state);
        }
        return context.getString(R.string.wireless_charging_state_and_duration, remainingLabel);
    }

    private static CharSequence getLinkify(final Context context) {
        final Intent helpIntent =
                HelpUtils.getHelpIntent(
                        context,
                        context.getString(com.android.settings.R.string.help_url_wireless_charging),
                        context.getClass().getName());
        return AnnotationSpan.linkify(
                context.getText(R.string.wireless_charging_learn_more),
                new AnnotationSpan.LinkInfo(
                        "url",
                        view -> {
                            FeatureFactory.getFeatureFactory()
                                    .getMetricsFeatureProvider()
                                    .action(
                                            context,
                                            SettingsEnums.ACTION_WIRELESS_CHARGING_LEARN_MORE);
                            view.startActivityForResult(helpIntent, 0);
                        }));
    }
}
