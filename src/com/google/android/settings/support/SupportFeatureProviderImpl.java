/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.support;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;

import com.android.settings.Utils;
import com.android.settings.activityembedding.ActivityEmbeddingRulesController;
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
    private static final int REQUEST_CODE_SUPPORT = 0;
    private static final long YOUNG_DEVICE_MAX_AGE_DAYS = 30;

    static final String ACCOUNT_TYPE = "com.google";
    static final String HUB_FEATURE_FLAG = "Hub__enable_hub_preference";

    private Boolean mHubEnabled;

    @VisibleForTesting
    Account[] getSupportEligibleAccounts(Context context) {
        return AccountManager.get(context).getAccountsByType(ACCOUNT_TYPE);
    }

    @Override
    public void startSupport(Activity activity) {
        if (activity == null) {
            return;
        }
        if (isHubEnabled(activity)) {
            try {
                activity.startActivityForResult(
                        new Intent(ACTION_PIXEL_SUPPORT).setPackage(PIXEL_SUPPORT_PACKAGE),
                        REQUEST_CODE_SUPPORT);
                return;
            } catch (Exception e) {
                Log.e(TAG, "Failed to start Pixel Support activity", e);
            }
        }
        Account[] accounts = getSupportEligibleAccounts(activity);
        Account account = accounts.length != 0 ? accounts[0] : null;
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
        activity.startActivityForResult(intent, REQUEST_CODE_SUPPORT);
    }

    @Override
    public boolean isSupportTwoPane(Context context) {
        return isHubEnabled(context);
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
        ActivityEmbeddingRulesController.registerTwoPanePairRuleForSettingsHome(
                context,
                new ComponentName(PIXEL_SUPPORT_PACKAGE, "*"),
                ACTION_PIXEL_SUPPORT,
                /* clearTop= */ true);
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
        if (mHubEnabled == null) {
            mHubEnabled =
                    PhenotypeProxy.getBooleanFlagByPackageAndKey(
                            context,
                            context.getString(
                                    com.android.settings.R.string
                                            .config_settingsintelligence_package_name),
                            HUB_FEATURE_FLAG,
                            false);
        }
        return mHubEnabled;
    }
}
