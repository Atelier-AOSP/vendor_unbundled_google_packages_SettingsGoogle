/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.support;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.settings.Utils;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.overlay.SupportFeatureProvider;
import com.android.settingslib.search.SearchIndexableRaw;
import com.android.settingslib.widget.SettingsThemeHelper;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;

/** Opens Pixel Support (the device hub) or the legacy Settings Intelligence help. */
public class SupportFeatureProviderImpl implements SupportFeatureProvider {
    private static final String TAG = "SupportFeatureProviderImpl";
    private static final String PIXEL_SUPPORT_PACKAGE = "com.google.android.apps.pixel.support";
    private static final String ACTION_PIXEL_SUPPORT = PIXEL_SUPPORT_PACKAGE + ".ACTION_SUPPORT";
    private static final String ACTION_LAUNCH_HELP = "com.android.settings.action.LAUNCH_HELP";
    private static final String EXTRA_IS_YOUNG_DEVICE = "isYoungDevice";
    private static final String EXTRA_SEND_PACKAGE_NAME = "sendPackageName";
    private static final String EXTRA_PSD_KEYS = "psdKeys";
    private static final String EXTRA_PSD_VALUES = "psdValues";
    private static final String EXTRA_ACCOUNT = "account";
    private static final long DEBOUNCE_MS = 500;
    private static final long YOUNG_DEVICE_MAX_AGE_DAYS = 30;

    static final String ACCOUNT_TYPE = "com.google";
    static final String HUB_FEATURE_FLAG = "Hub__enable_hub_preference";

    private long mLastSupportStartTime = 0;

    @VisibleForTesting
    Account[] getSupportEligibleAccounts(Context context) {
        return AccountManager.get(context).getAccountsByType(ACCOUNT_TYPE);
    }

    @Override
    public void startSupport(Activity activity) {
        long now = SystemClock.elapsedRealtime();
        if (mLastSupportStartTime != 0 && now - mLastSupportStartTime < DEBOUNCE_MS) {
            Log.d(TAG, "startSupport: debounced");
            return;
        }
        mLastSupportStartTime = now;
        if (activity == null) {
            return;
        }
        if (isSupportAppOnTop(activity)) {
            Log.d(TAG, "startSupport: Support app is already on top, ignoring click.");
            return;
        }
        Account[] accounts = getSupportEligibleAccounts(activity);
        Account account = accounts.length != 0 ? accounts[0] : null;
        if (isHubEnabled(activity)) {
            try {
                Intent intent =
                        new Intent(ACTION_PIXEL_SUPPORT)
                                .addFlags(
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                Log.d(TAG, "startSupport: launching hub with SINGLE_TOP and CLEAR_TOP");
                activity.startActivity(intent);
                return;
            } catch (Exception e) {
                Log.e(TAG, "Failed to start Pixel Support activity", e);
            }
        }
        Intent intent = new Intent(ACTION_LAUNCH_HELP);
        String settingsIntelligencePackage =
                FeatureFactory.getFeatureFactory()
                        .getSearchFeatureProvider()
                        .getSettingsIntelligencePkgName(activity);
        if (Utils.isPackageEnabled(activity, settingsIntelligencePackage)) {
            intent.setPackage(settingsIntelligencePackage);
            intent.putExtra(
                    EXTRA_IS_YOUNG_DEVICE,
                    PsdValuesLoader.getDeviceAgeInDays(activity.getContentResolver())
                                    <= YOUNG_DEVICE_MAX_AGE_DAYS
                            ? "1"
                            : "0");
            PsdBundle psdBundle =
                    PsdValuesLoader.makePsdBundle(activity, PsdValuesLoader.TYPE_SUPPORT);
            intent.putExtra(
                    EXTRA_SEND_PACKAGE_NAME,
                    activity.getResources().getBoolean(android.R.bool.config_sendPackageName));
            intent.putExtra(EXTRA_PSD_KEYS, psdBundle.getKeys());
            intent.putExtra(EXTRA_PSD_VALUES, psdBundle.getValues());
            intent.putExtra(EXTRA_ACCOUNT, account);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Log.d(TAG, "startSupport: launching legacy help with SINGLE_TOP and CLEAR_TOP");
        activity.startActivity(intent);
    }

    private boolean isSupportAppOnTop(Activity activity) {
        ActivityManager activityManager = activity.getSystemService(ActivityManager.class);
        if (activityManager == null) {
            return false;
        }
        for (ActivityManager.AppTask task : activityManager.getAppTasks()) {
            ActivityManager.RecentTaskInfo taskInfo = task.getTaskInfo();
            if (taskInfo == null || taskInfo.taskId != activity.getTaskId()) {
                continue;
            }
            ComponentName topActivity = taskInfo.topActivity;
            if (topActivity == null) {
                continue;
            }
            String packageName = topActivity.getPackageName();
            String settingsIntelligencePackage =
                    FeatureFactory.getFeatureFactory()
                            .getSearchFeatureProvider()
                            .getSettingsIntelligencePkgName(activity);
            if (PIXEL_SUPPORT_PACKAGE.equals(packageName)
                    || (settingsIntelligencePackage != null
                            && settingsIntelligencePackage.equals(packageName))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void applyOverrides(Context context, Preference preference) {
        if (!isHubEnabled(context)) {
            return;
        }
        preference.setTitle(R.string.device_hub_title);
        preference.setSummary(R.string.device_hub_summary);
        preference.setIcon(
                SettingsThemeHelper.isExpressiveTheme(context)
                        ? R.drawable.ic_device_hub_expressive
                        : R.drawable.ic_device_hub);
    }

    @Override
    public void applyOverrides(Context context, SearchIndexableRaw data) {
        if (!isHubEnabled(context)) {
            return;
        }
        data.title = context.getString(R.string.device_hub_title);
        data.screenTitle = context.getString(R.string.device_hub_title);
        data.summaryOn = context.getString(R.string.device_hub_summary);
    }

    private boolean isHubEnabled(Context context) {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                context,
                context.getString(
                        com.android.settings.R.string.config_settingsintelligence_package_name),
                HUB_FEATURE_FLAG,
                false);
    }
}
