/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.app.settings.SettingsEnums;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.UserManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.Log;
import android.util.Pair;

import androidx.annotation.VisibleForTesting;

import com.android.settings.core.InstrumentedPreferenceFragment;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.fuelgauge.BatteryInfo;
import com.android.settings.fuelgauge.PowerUsageFeatureProviderImpl;
import com.android.settings.fuelgauge.batteryusage.BatteryAdvanceInfoController;
import com.android.settings.fuelgauge.batteryusage.BatteryDiffData;
import com.android.settings.fuelgauge.batteryusage.BatteryEvent;
import com.android.settings.fuelgauge.batteryusage.DetectRequestSourceType;
import com.android.settings.fuelgauge.batteryusage.PowerAnomalyEventList;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.fuelgauge.Estimate;
import com.android.settingslib.fuelgauge.EstimateKt;
import com.android.settingslib.utils.PowerUtil;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;
import com.google.android.settings.fuelgauge.adaptivecharging.AdaptiveChargingUtils;
import com.google.android.settings.fuelgauge.batteryadvanceinfo.BatteryAdvanceInfoGoogleController;
import com.google.android.settings.fuelgauge.batteryadvanceinfo.BatteryAdvanceInfoSettings;
import com.google.android.systemui.googlebattery.AdaptiveChargingManager;
import com.google.android.systemui.googlebattery.GoogleBatteryManager;

import vendor.google.google_battery.DockDefendStatus;
import vendor.google.google_battery.Feature;
import vendor.google.google_battery.IGoogleBattery;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class PowerUsageFeatureProviderGoogleImpl extends PowerUsageFeatureProviderImpl {
    private static final String TAG = "PowerUsageFeatureProviderGoogleImpl";

    private static final String TURBO_PACKAGE_NAME = "com.google.android.apps.turbo";
    private static final String TURBO_ESTIMATED_TIME_REMAINING_AUTHORITY =
            "com.google.android.apps.turbo.estimated_time_remaining";
    private static final String TURBO_TIME_REMAINING_PATH = "time_remaining";
    private static final String AICORE_PACKAGE_NAME = "com.google.android.aicore";
    private static final String BATTERY_ADVANCED_INFO_CONDITIONS =
            "battery_advanced_info_conditions";
    private static final String KEY_DEFAULT_DEFEND_MODE = "default_defend_mode";
    private static final String KEY_DEVICE_BUILD_METADATA_1 = "device_build_metadata_1";
    private static final String KEY_DEVICE_BUILD_METADATA_2 = "device_build_metadata_2";
    private static final String[] PACKAGES_SERVICE = {"com.google.android.gms"};

    static final String ACTION_RESUME_CHARGING = "PNW.defenderResumeCharging.settings";
    static final String AVERAGE_BATTERY_LIFE_COL = "average_battery_life";
    static final String BATTERY_ESTIMATE_BASED_ON_USAGE_COL = "is_based_on_usage";
    static final String BATTERY_ESTIMATE_COL = "battery_estimate";
    static final String BATTERY_LEVEL_COL = "battery_level";
    static final int CUSTOMIZED_TO_USER = 1;
    static final String DWELL_DEFEND_TRIGGER_KEY = "ACTIVE";
    static final String EXTRA_IS_DOCK_DEFENDER = "is_dock_defender";
    static final int GOOGLE_BATTERY_PROPERTY_STATE = 18;
    static final String PACKAGE_NAME_SYSTEMUI = "com.android.systemui";
    static final String SETTINGS_GLOBAL_BATTERY_MANAGER_DISABLED =
            "settingsgoogle:battery_manager_disabled";
    static final String TEMP_DEFEND_TRIGGER_KEY = " t=1";
    static final String TIMESTAMP_COL = "timestamp_millis";

    @VisibleForTesting AdaptiveChargingManager mAdaptiveChargingManager;

    private final String mSettingsIntelligencePackageName;
    private AiCoreProcessor mAiCoreProcessor;
    private Optional<Boolean> mBatteryUsageEnabled = Optional.empty();
    private Optional<Boolean> mBatteryTipsEnabled = Optional.empty();
    private Optional<Boolean> mRestrictedModeOverwriteEnabled = Optional.empty();
    private Optional<Boolean> mForceExpireAppOptimizationModeEnabled = Optional.empty();
    private Optional<Boolean> mAppOptimizationModeLogged = Optional.empty();
    private Optional<Boolean> mAppWakeLockDataCollectionEnabled = Optional.empty();
    private Optional<Boolean> mBatteryUsageReattributeEnabled = Optional.empty();
    private Optional<Boolean> mAccumulatedBatteryUsageStatsDumpEnabled = Optional.empty();
    private Optional<Boolean> mForceHideBatteryReattributeItem = Optional.empty();
    private Optional<List<String>> mSystemAppsAllowlist = Optional.empty();
    private Optional<Double> mBatteryUsageListScreenOnTimeThresholdMs = Optional.empty();
    private Optional<Double> mBatteryUsageListConsumePowerThreshold = Optional.empty();
    private Optional<Double> mBatteryUsageUnexpectedResetErrorPowerThreshold = Optional.empty();
    private Optional<Double> mBatteryCapacity = Optional.empty();
    private Optional<Double> mBatteryUsageOverCalcPowerDrainThreshold = Optional.empty();
    private Optional<Integer> mDataRetentionDays = Optional.empty();
    private Optional<Long> mBatteryUsageStatsMaxAgeMsForUi = Optional.empty();
    private Optional<Long> mBatteryUsageStatsMaxAgeMsForSnapshot = Optional.empty();
    private Optional<Long> mBatteryUsageResetErrorTimeThresholdMs = Optional.empty();
    private Set<Integer> mOthersSystemComponentSet;
    private Set<String> mOthersCustomComponentNameSet;
    private Set<Integer> mHideSystemComponentSet;
    private Set<String> mHideApplicationSet;
    private Set<String> mHideBackgroundUsageTimeSet;
    private Set<String> mIgnoreScreenOnTimeTaskRootSet;

    private static boolean enablePowerManagerBatteryEstimates() {
        return true;
    }

    public PowerUsageFeatureProviderGoogleImpl(Context context) {
        super(context);
        mSettingsIntelligencePackageName =
                mContext.getString(
                        com.android.settings.R.string.config_settingsintelligence_package_name);
    }

    @Override
    public boolean isBatteryUsageEnabled() {
        if (mBatteryUsageEnabled.isEmpty()) {
            mBatteryUsageEnabled =
                    Optional.of(
                            !getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_battery_usage_disabled"));
        }
        return mBatteryUsageEnabled.get();
    }

    @Override
    public boolean isBatteryTipsEnabled() {
        if (mBatteryTipsEnabled.isEmpty()) {
            mBatteryTipsEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag("BatteryUsage__is_battery_tips_enabled"));
        }
        return mBatteryTipsEnabled.get();
    }

    @Override
    public boolean isRestrictedModeOverwriteEnabled() {
        if (mRestrictedModeOverwriteEnabled.isEmpty()) {
            mRestrictedModeOverwriteEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_restricted_mode_overwrite_enabled"));
        }
        return mRestrictedModeOverwriteEnabled.get();
    }

    @Override
    public boolean isForceExpireAppOptimizationModeEnabled() {
        if (mForceExpireAppOptimizationModeEnabled.isEmpty()) {
            mForceExpireAppOptimizationModeEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_force_expire_app_optimization_mode_enabled"));
        }
        return mForceExpireAppOptimizationModeEnabled.get();
    }

    @Override
    public boolean isAppOptimizationModeLogged() {
        if (mAppOptimizationModeLogged.isEmpty()) {
            mAppOptimizationModeLogged =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_app_optimization_mode_logged"));
        }
        return mAppOptimizationModeLogged.get();
    }

    @Override
    public long getBatteryUsageStatsMaxAgeMs(boolean isFromPeriodJob) {
        if (mBatteryUsageStatsMaxAgeMsForUi.isEmpty()) {
            mBatteryUsageStatsMaxAgeMsForUi =
                    Optional.of(
                            PhenotypeProxy.getLongFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_stats_max_age_ms_for_ui",
                                    -1L));
            Log.d(TAG, "mBatteryUsageStatsMaxAgeMsForUi: " + mBatteryUsageStatsMaxAgeMsForUi);
        }
        if (mBatteryUsageStatsMaxAgeMsForSnapshot.isEmpty()) {
            mBatteryUsageStatsMaxAgeMsForSnapshot =
                    Optional.of(
                            PhenotypeProxy.getLongFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_stats_max_age_ms_for_snapshot",
                                    -1L));
            Log.d(
                    TAG,
                    "mBatteryUsageStatsMaxAgeMsForSnapshot: "
                            + mBatteryUsageStatsMaxAgeMsForSnapshot);
        }
        return isFromPeriodJob
                ? mBatteryUsageStatsMaxAgeMsForSnapshot.get()
                : mBatteryUsageStatsMaxAgeMsForUi.get();
    }

    @Override
    public double getBatteryUsageListScreenOnTimeThresholdMs() {
        if (mBatteryUsageListScreenOnTimeThresholdMs.isEmpty()) {
            mBatteryUsageListScreenOnTimeThresholdMs =
                    Optional.of(
                            PhenotypeProxy.getDoubleFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_list_screen_on_time_threshold_in_ms",
                                    100.0));
        }
        return mBatteryUsageListScreenOnTimeThresholdMs.get();
    }

    @Override
    public double getBatteryUsageListConsumePowerThreshold() {
        if (mBatteryUsageListConsumePowerThreshold.isEmpty()) {
            mBatteryUsageListConsumePowerThreshold =
                    Optional.of(
                            PhenotypeProxy.getDoubleFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_list_consume_power_threshold",
                                    1.0));
        }
        return mBatteryUsageListConsumePowerThreshold.get();
    }

    @Override
    public long getBatteryUsageResetErrorTimeThresholdMs() {
        if (mBatteryUsageResetErrorTimeThresholdMs.isEmpty()) {
            mBatteryUsageResetErrorTimeThresholdMs =
                    Optional.of(
                            PhenotypeProxy.getLongFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_reset_error_time_threshold_ms",
                                    Duration.ofSeconds(30).toMillis()));
        }
        return mBatteryUsageResetErrorTimeThresholdMs.get();
    }

    @Override
    public double getBatteryUsageResetErrorPowerThreshold() {
        if (mBatteryUsageUnexpectedResetErrorPowerThreshold.isEmpty()) {
            mBatteryUsageUnexpectedResetErrorPowerThreshold =
                    Optional.of(
                            PhenotypeProxy.getDoubleFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__battery_usage_reset_error_power_threshold",
                                    5.0));
        }
        return mBatteryUsageUnexpectedResetErrorPowerThreshold.get();
    }

    @Override
    public double getBatteryUsageOverCalcPowerDrainThreshold() {
        if (mBatteryUsageOverCalcPowerDrainThreshold.isEmpty()) {
            double threshold =
                    PhenotypeProxy.getDoubleFlagByPackageAndKey(
                            mContext,
                            mSettingsIntelligencePackageName,
                            "BatteryUsage__battery_usage_over_calc_power_drain_threshold",
                            0.0);
            Log.d(TAG, "BatteryUsageOverCalcPowerDrainThreshold = " + threshold);
            if (threshold == 0.0) {
                threshold = getBatteryCapacity();
            }
            mBatteryUsageOverCalcPowerDrainThreshold = Optional.of(threshold);
        }
        return mBatteryUsageOverCalcPowerDrainThreshold.get();
    }

    @Override
    public List<String> getSystemAppsAllowlist() {
        if (mSystemAppsAllowlist.isEmpty()) {
            mSystemAppsAllowlist =
                    Optional.of(
                            PhenotypeProxy.getStringListFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__allowlist_system_apps",
                                    List.of(
                                            "com.google.android.gms",
                                            "com.google.android.apps.nexuslauncher")));
        }
        return mSystemAppsAllowlist.get();
    }

    @Override
    public int getDataRetentionDays() {
        if (mDataRetentionDays.isEmpty()) {
            mDataRetentionDays =
                    Optional.of(
                            PhenotypeProxy.getIntFlagByPackageAndKey(
                                    mContext,
                                    mSettingsIntelligencePackageName,
                                    "BatteryUsage__data_retention_days",
                                    9));
        }
        return mDataRetentionDays.get();
    }

    @VisibleForTesting
    void setPackageManager(PackageManager packageManager) {
        mPackageManager = packageManager;
    }

    @Override
    public Estimate getEnhancedBatteryPrediction(Context context) {
        if (isEnhancedBatteryPredictionBackedByTurbo(context)) {
            return getTurboBatteryPrediction(context);
        }
        if (enablePowerManagerBatteryEstimates()) {
            return getPowerManagerBatteryPrediction(context);
        }
        return null;
    }

    private Estimate getTurboBatteryPrediction(Context context) {
        Uri uri = getEnhancedBatteryPredictionUri();
        try (ContentProviderClient client =
                context.getContentResolver().acquireUnstableContentProviderClient(uri)) {
            if (client == null) {
                return null;
            }
            try (Cursor cursor = client.query(uri, null, null, null, null)) {
                if (cursor == null || !cursor.moveToFirst()) {
                    return null;
                }
                int basedOnUsageIndex = cursor.getColumnIndex(BATTERY_ESTIMATE_BASED_ON_USAGE_COL);
                boolean isBasedOnUsage =
                        basedOnUsageIndex == -1 || cursor.getInt(basedOnUsageIndex) == 1;
                int averageBatteryLifeIndex = cursor.getColumnIndex(AVERAGE_BATTERY_LIFE_COL);
                long averageBatteryLife = EstimateKt.AVERAGE_TIME_TO_DISCHARGE_UNKNOWN;
                if (averageBatteryLifeIndex != -1) {
                    long averageBatteryLifeMs = cursor.getLong(averageBatteryLifeIndex);
                    if (averageBatteryLifeMs != EstimateKt.AVERAGE_TIME_TO_DISCHARGE_UNKNOWN) {
                        long threshold = Duration.ofMinutes(15).toMillis();
                        if (Duration.ofMillis(averageBatteryLifeMs).compareTo(Duration.ofDays(1))
                                >= 0) {
                            threshold = Duration.ofHours(1).toMillis();
                        }
                        averageBatteryLife =
                                PowerUtil.roundTimeToNearestThreshold(
                                        averageBatteryLifeMs, threshold);
                    }
                }
                return new Estimate(
                        cursor.getLong(cursor.getColumnIndex(BATTERY_ESTIMATE_COL)),
                        isBasedOnUsage,
                        averageBatteryLife);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to query battery prediction", e);
        }
        return null;
    }

    private Estimate getPowerManagerBatteryPrediction(Context context) {
        PowerManager powerManager = context.getSystemService(PowerManager.class);
        if (powerManager == null) {
            return null;
        }
        Duration prediction = powerManager.getBatteryDischargePrediction();
        if (prediction == null) {
            return null;
        }
        return new Estimate(
                prediction.toMillis(),
                powerManager.isBatteryDischargePredictionPersonalized(),
                EstimateKt.AVERAGE_TIME_TO_DISCHARGE_UNKNOWN);
    }

    @Override
    public boolean isEnhancedBatteryPredictionEnabled(Context context) {
        if (isEnhancedBatteryPredictionBackedByTurbo(context)) {
            return true;
        }
        if (!enablePowerManagerBatteryEstimates()) {
            return false;
        }
        PowerManager powerManager = context.getSystemService(PowerManager.class);
        return powerManager != null && powerManager.getBatteryDischargePrediction() != null;
    }

    @VisibleForTesting
    boolean isEnhancedBatteryPredictionBackedByTurbo(Context context) {
        if (!isTurboEnabled(context)) {
            return false;
        }
        try {
            return mPackageManager.getPackageInfo(
                            TURBO_PACKAGE_NAME, PackageManager.MATCH_DISABLED_COMPONENTS)
                    .applicationInfo
                    .enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private Uri getEnhancedBatteryPredictionUri() {
        return new Uri.Builder()
                .scheme("content")
                .authority(TURBO_ESTIMATED_TIME_REMAINING_AUTHORITY)
                .appendPath(TURBO_TIME_REMAINING_PATH)
                .build();
    }

    @VisibleForTesting
    double getBatteryCapacity() {
        if (mBatteryCapacity.isEmpty()) {
            BatteryManager batteryManager = mContext.getSystemService(BatteryManager.class);
            if (batteryManager != null) {
                int chargeCounter =
                        batteryManager.getIntProperty(
                                BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
                int capacity =
                        batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                if (chargeCounter > 0 && capacity > 0) {
                    // uAh per percent (integer division, as stock) to full capacity in mAh.
                    double batteryCapacity = (chargeCounter / capacity) * 0.1;
                    Log.d(TAG, "BatteryCapacity(BatteryManager): " + batteryCapacity);
                    mBatteryCapacity = Optional.of(batteryCapacity);
                }
            }
        }
        if (mBatteryCapacity.isEmpty()) {
            mBatteryCapacity =
                    Optional.of(
                            PhenotypeProxy.getDoubleFlagByPackageAndKey(
                                    mContext,
                                    TURBO_PACKAGE_NAME,
                                    "BatteryAdvancedInfo__prompt_construction_default_estimated_mah",
                                    4500.0));
            Log.d(TAG, "BatteryCapacity(PhenotypeProxy): " + mBatteryCapacity.get());
        }
        return mBatteryCapacity.get();
    }

    @VisibleForTesting
    boolean isTurboEnabled(Context context) {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                context,
                TURBO_PACKAGE_NAME,
                "NudgesBatteryEstimates__estimated_time_remaining_provider_enabled",
                false);
    }

    private AdaptiveChargingManager getAdaptiveChargingManager() {
        if (mAdaptiveChargingManager == null) {
            mAdaptiveChargingManager = new AdaptiveChargingManager(mContext);
        }
        return mAdaptiveChargingManager;
    }

    @Override
    public boolean delayHourlyJobWhenBooting() {
        return false;
    }

    @Override
    public BatteryAdvanceInfoController getBatteryAdvanceInfoController(
            Context context,
            Lifecycle lifecycle,
            InstrumentedPreferenceFragment fragment,
            BatteryAdvanceInfoController.BatteryAdvanceInfoCallback callback) {
        if (isBatteryAdvanceInfoEnabled()) {
            return new BatteryAdvanceInfoGoogleController(context, lifecycle, fragment, callback);
        }
        return null;
    }

    @Override
    public Intent getResumeChargeIntent(boolean isDockDefender) {
        return new Intent(ACTION_RESUME_CHARGING)
                .setPackage(PACKAGE_NAME_SYSTEMUI)
                .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND)
                .putExtra(EXTRA_IS_DOCK_DEFENDER, isDockDefender);
    }

    @Override
    public String getFullChargeIntentAction() {
        return Intent.ACTION_POWER_DISCONNECTED;
    }

    @Override
    public synchronized Set<Integer> getOthersSystemComponentSet() {
        if (mOthersSystemComponentSet == null) {
            mOthersSystemComponentSet =
                    toIntSet(R.array.allowlist_others_system_compenents_in_battery_usage);
        }
        return mOthersSystemComponentSet;
    }

    @Override
    public synchronized Set<String> getOthersCustomComponentNameSet() {
        if (mOthersCustomComponentNameSet == null) {
            mOthersCustomComponentNameSet =
                    toStringSet(R.array.allowlist_others_custom_compenent_names_in_battery_usage);
        }
        return mOthersCustomComponentNameSet;
    }

    @Override
    public synchronized Set<Integer> getHideSystemComponentSet() {
        if (mHideSystemComponentSet == null) {
            mHideSystemComponentSet =
                    toIntSet(R.array.allowlist_hide_system_compenents_in_battery_usage);
        }
        return mHideSystemComponentSet;
    }

    @Override
    public synchronized Set<String> getHideApplicationSet() {
        if (mHideApplicationSet == null) {
            mHideApplicationSet = toStringSet(R.array.allowlist_hide_entry_in_battery_usage);
        }
        return mHideApplicationSet;
    }

    @Override
    public synchronized Set<String> getHideBackgroundUsageTimeSet() {
        if (mHideBackgroundUsageTimeSet == null) {
            mHideBackgroundUsageTimeSet =
                    toStringSet(R.array.allowlist_hide_background_in_battery_usage);
        }
        return mHideBackgroundUsageTimeSet;
    }

    @Override
    public synchronized Set<String> getIgnoreScreenOnTimeTaskRootSet() {
        if (mIgnoreScreenOnTimeTaskRootSet == null) {
            mIgnoreScreenOnTimeTaskRootSet =
                    toStringSet(R.array.allowlist_ignore_screen_on_time_in_battery_usage);
        }
        return mIgnoreScreenOnTimeTaskRootSet;
    }

    @Override
    public boolean isBatteryDefend(BatteryInfo info) {
        Pair<IGoogleBattery, IBinder.DeathRecipient> halInterface = initHalInterface();
        if (halInterface.first == null) {
            Log.e(TAG, "Settings cannot init hal interface");
            return false;
        }
        try {
            String dwellStatus = fetchFeatureStatus(halInterface.first, Feature.DWELL_DEFEND, true);
            String tempStatus = fetchFeatureStatus(halInterface.first, Feature.TEMP_DEFEND, true);
            Settings.Secure.putInt(
                    mContext.getContentResolver(),
                    KEY_DEFAULT_DEFEND_MODE,
                    isTempDefend(tempStatus) ? 1 : 0);
            Log.d(TAG, "dwell status: " + dwellStatus + ", temp status: " + tempStatus);
            return isDwellDefend(dwellStatus) || isTempDefend(tempStatus);
        } catch (Exception e) {
            Log.e(TAG, "get defender status failed.", e);
            return false;
        } finally {
            destroyHalInterface(halInterface);
        }
    }

    @Override
    public boolean isExtraDefend() {
        Pair<IGoogleBattery, IBinder.DeathRecipient> halInterface = initHalInterface();
        if (halInterface.first == null) {
            Log.e(TAG, "Settings cannot init hal interface");
            return false;
        }
        try {
            int dockDefendStatus = halInterface.first.getDockDefendStatus();
            Log.d(TAG, "get dock defend status success: " + dockDefendStatus);
            return dockDefendStatus == DockDefendStatus.TRIGGERED;
        } catch (Exception e) {
            Log.e(TAG, "get dock defend status failed. ", e);
            return false;
        } finally {
            destroyHalInterface(halInterface);
        }
    }

    @Override
    public PowerAnomalyEventList detectPowerAnomaly(
            Context context, double displayDrain, DetectRequestSourceType detectRequestSourceType) {
        Context appContext = context.getApplicationContext();
        if (UserManager.isDeviceInDemoMode(appContext)) {
            Log.w(TAG, "detectPowerAnomaly() skip for demo mode");
            return null;
        }
        Log.d(TAG, "isBatteryTipsEnabled = " + isBatteryTipsEnabled());
        Log.d(TAG, "isAppWakeLockDataCollectionEnabled = " + isAppWakeLockDataCollectionEnabled());
        if (!isBatteryTipsEnabled()) {
            return null;
        }
        return AnomalyDetectionUtils.detectPowerAnomaly(
                appContext,
                displayDrain,
                detectRequestSourceType,
                isAppWakeLockDataCollectionEnabled());
    }

    @Override
    public String getBuildMetadata1(Context context) {
        return String.valueOf(Utils.isPixelDevice(context));
    }

    @Override
    public String getBuildMetadata2(Context context) {
        return String.valueOf(Utils.isPixelTabletDevice(context));
    }

    @Override
    public boolean isValidToRestoreOptimizationMode(ArrayMap<String, String> deviceInfoMap) {
        if (deviceInfoMap == null || deviceInfoMap.isEmpty()) {
            return false;
        }
        return toBoolean(deviceInfoMap.get(KEY_DEVICE_BUILD_METADATA_1))
                || toBoolean(deviceInfoMap.get(KEY_DEVICE_BUILD_METADATA_2));
    }

    @Override
    public boolean isBatteryUsageReattributeEnabled() {
        if (mBatteryUsageReattributeEnabled.isEmpty()) {
            mBatteryUsageReattributeEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_battery_usage_reattribute_enabled"));
            Log.d(TAG, "mBatteryUsageReattributeEnabled: " + mBatteryUsageReattributeEnabled);
        }
        return mBatteryUsageReattributeEnabled.get();
    }

    @Override
    public boolean isAccumulatedBatteryUsageStatsDumpEnabled() {
        if (mAccumulatedBatteryUsageStatsDumpEnabled.isEmpty()) {
            mAccumulatedBatteryUsageStatsDumpEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_accumulated_battery_usage_stats_dump_enabled"));
        }
        return mAccumulatedBatteryUsageStatsDumpEnabled.get();
    }

    @Override
    public boolean isBatteryAdvanceInfoEnabled() {
        if (!PhenotypeProxy.getBooleanFlagByPackageAndKey(
                mContext,
                TURBO_PACKAGE_NAME,
                "BatteryAdvancedInfo__battery_advanced_info_enabled",
                false)) {
            return false;
        }
        if (Settings.Global.getInt(
                        mContext.getContentResolver(), BATTERY_ADVANCED_INFO_CONDITIONS, 0)
                == 0) {
            return false;
        }
        return PhenotypeProxy.getStringListFlagByPackageAndKey(
                        mContext,
                        TURBO_PACKAGE_NAME,
                        "BatteryAdvancedInfo__battery_advanced_info_supported_languages",
                        Arrays.asList("en"))
                .contains(
                        mContext.getResources()
                                .getConfiguration()
                                .getLocales()
                                .get(0)
                                .getLanguage());
    }

    @Override
    public boolean isBatteryAdvanceInfoVersionEligible(Context context) {
        int availableCoreVersion =
                PhenotypeProxy.getIntFlagByPackageAndKey(
                        context,
                        TURBO_PACKAGE_NAME,
                        "BatteryAdvancedInfo__battery_advanced_info_available_core_version",
                        -1);
        if (availableCoreVersion <= 0) {
            return false;
        }
        try {
            return (int)
                            mPackageManager.getApplicationInfo(AICORE_PACKAGE_NAME, 0)
                                    .longVersionCode
                    >= availableCoreVersion;
        } catch (Exception e) {
            Log.e(TAG, "failed to check battery advance info version: ", e);
            return false;
        }
    }

    @Override
    public void launchBatteryAdvanceInfoMenu(Context context) {
        try {
            new SubSettingLauncher(context)
                    .setDestination(BatteryAdvanceInfoSettings.class.getName())
                    .setSourceMetricsCategory(SettingsEnums.BATTERY_ADVANCED_INFO_SETTINGS)
                    .launch();
        } catch (Exception e) {
            Log.e(TAG, "failed to launchBatteryAdvanceInfoMenu()", e);
        }
    }

    @Override
    public boolean processBatteryReattributeData(
            Context context,
            Map<Long, BatteryDiffData> batteryDiffDataMap,
            List<BatteryEvent> batteryEventList,
            boolean isFromPeriodJob) {
        try {
            return processBatteryReattributeDataInternal(
                    context, batteryDiffDataMap, batteryEventList, isFromPeriodJob);
        } catch (Exception e) {
            Log.e(TAG, "failed to processBatteryReattributeData()", e);
            return false;
        }
    }

    private boolean processBatteryReattributeDataInternal(
            Context context,
            Map<Long, BatteryDiffData> batteryDiffDataMap,
            List<BatteryEvent> batteryEventList,
            boolean isFromPeriodJob) {
        if (batteryDiffDataMap == null || batteryDiffDataMap.isEmpty()) {
            return false;
        }
        if (!isBatteryUsageReattributeEnabled()) {
            Log.w(TAG, "processBatteryReattributeData: disabled");
            return false;
        }
        if (mAiCoreProcessor == null) {
            mAiCoreProcessor = new AiCoreProcessor(context, isForceHideBatteryReattributeItem());
        }
        mAiCoreProcessor.collectAndProcessData(
                batteryDiffDataMap, batteryEventList, isFromPeriodJob);
        return true;
    }

    @Override
    public boolean isSmartBatterySupported() {
        return AdaptiveChargingUtils.isAvailable(getAdaptiveChargingManager())
                && AdaptiveChargingUtils.isAdaptiveChargingVisible(mContext);
    }

    private boolean isAppWakeLockDataCollectionEnabled() {
        if (mAppWakeLockDataCollectionEnabled.isEmpty()) {
            mAppWakeLockDataCollectionEnabled =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_app_wake_lock_data_collection_enabled"));
        }
        return mAppWakeLockDataCollectionEnabled.get();
    }

    private boolean isForceHideBatteryReattributeItem() {
        if (mForceHideBatteryReattributeItem.isEmpty()) {
            mForceHideBatteryReattributeItem =
                    Optional.of(
                            getSettingsIntelligenceFlag(
                                    "BatteryUsage__is_force_hide_reattribute_source_item"));
            Log.d(TAG, "mForceHideBatteryReattributeItem: " + mForceHideBatteryReattributeItem);
        }
        return mForceHideBatteryReattributeItem.get();
    }

    private boolean getSettingsIntelligenceFlag(String key) {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                mContext, mSettingsIntelligencePackageName, key, false);
    }

    private Set<Integer> toIntSet(int arrayResId) {
        Set<Integer> set = new ArraySet<>();
        for (int value : mContext.getResources().getIntArray(arrayResId)) {
            set.add(value);
        }
        return set;
    }

    private Set<String> toStringSet(int arrayResId) {
        Set<String> set = new ArraySet<>();
        for (CharSequence value : mContext.getResources().getTextArray(arrayResId)) {
            set.add(value.toString());
        }
        return set;
    }

    private String fetchFeatureStatus(IGoogleBattery googleBattery, int feature, boolean retry) {
        if (googleBattery == null) {
            return null;
        }
        try {
            return googleBattery.getStringProperty(feature, GOOGLE_BATTERY_PROPERTY_STATE);
        } catch (Exception e) {
            Log.w(TAG, "Retry fetchFeatureStatus: feature= " + feature);
            if (retry) {
                Pair<IGoogleBattery, IBinder.DeathRecipient> halInterface = initHalInterface();
                if (halInterface.first == null) {
                    Log.e(TAG, "Init hal interface failed");
                }
                // Stock discards the retried status and still returns null.
                fetchFeatureStatus(halInterface.first, feature, false);
                destroyHalInterface(halInterface);
            } else {
                Log.w(TAG, "fetchFeatureStatus: feature= " + feature + " failed", e);
            }
            return null;
        }
    }

    private static boolean toBoolean(String value) {
        if (value != null && !value.isEmpty()) {
            try {
                return Boolean.parseBoolean(value);
            } catch (Exception e) {
                // Falls through to false.
            }
        }
        return false;
    }

    private static boolean isDwellDefend(String status) {
        return TextUtils.equals(status, DWELL_DEFEND_TRIGGER_KEY);
    }

    private static boolean isTempDefend(String status) {
        return status != null && status.contains(TEMP_DEFEND_TRIGGER_KEY);
    }

    @VisibleForTesting
    Pair<IGoogleBattery, IBinder.DeathRecipient> initHalInterface() {
        IBinder.DeathRecipient deathRecipient = () -> Log.e(TAG, "Settings serviceDied");
        return new Pair<>(GoogleBatteryManager.initHalInterface(deathRecipient), deathRecipient);
    }

    private static void destroyHalInterface(Pair<IGoogleBattery, IBinder.DeathRecipient> pair) {
        try {
            GoogleBatteryManager.destroyHalInterface(pair.first, pair.second);
        } catch (Exception e) {
            Log.e(TAG, "Settings cannot destroy hal interface");
        }
    }
}
