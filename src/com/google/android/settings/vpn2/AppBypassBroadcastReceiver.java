/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.util.Log;

import com.android.settings.overlay.FeatureFactory;

import com.google.common.collect.ImmutableList;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Receives VPN app bypass synchronization broadcasts from Pixel VPN. */
public class AppBypassBroadcastReceiver extends BroadcastReceiver {
    private static final String TAG = "AppBypassBroadcastReceiver";
    private static final String ACTION_REMOVE_UNINSTALLED_APP =
            "com.google.android.settings.action.REMOVE_UNINSTALLED_APP";
    private static final String ACTION_UPDATE_PREDEFINED_APP_EXCLUSION_LIST =
            "com.google.android.settings.action.UPDATE_PREDEFINED_APP_EXCLUSION_LIST";
    private static final String ACTION_UPDATE_CARRIER_APP_LIST =
            "com.google.android.settings.action.UPDATE_CARRIER_APP_LIST";
    private static final String ACTION_NOTIFY_PACKAGE_ADDED =
            "com.google.android.settings.action.NOTIFY_PACKAGE_ADDED";
    private static final String ACTION_RESTORE_APP_BYPASS_SETTINGS =
            "com.google.android.settings.action.RESTORE_APP_BYPASS_SETTINGS";

    private static final String EXTRA_UPDATE_PREDEFINED_APP_EXCLUSION_LIST =
            "com.google.android.wildlife.extra.UPDATE_PREDEFINED_APP_EXCLUSION_LIST";
    private static final String EXTRA_IGNORE_VPN_FOR_CARRIER_APPS = "ignore_vpn_for_carrier_apps";
    private static final String EXTRA_SHOW_NOTIFICATION_SETTINGS =
            "com.google.android.wildlife.extra.EXTRA_SHOW_NOTIFICATION_SETTINGS";
    private static final String EXTRA_CARRIER_APP_LIST =
            "com.google.android.wildlife.extra.CARRIER_APP_LIST";
    private static final String EXTRA_SHOW_BYPASS_CARRIER_APP_NOTIFICATION =
            "com.google.android.wildlife.extra.SHOW_BYPASS_CARRIER_APP_NOTIFICATION";
    private static final String EXTRA_NEW_PACKAGE_NAME =
            "com.google.android.wildlife.extra.NEW_PACKAGE_NAME";
    private static final String EXTRA_APP_BYPASS_LIST =
            "com.google.android.wildlife.extra.APP_BYPASS_LIST";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!FeatureFactory.getFeatureFactory()
                .getAdvancedVpnFeatureProvider()
                .isAdvancedVpnSupported(context)) {
            Log.w(TAG, "Not support advanced Vpn");
            return;
        }
        if (TextUtils.equals(ACTION_REMOVE_UNINSTALLED_APP, intent.getAction())) {
            AppBypassUtils.removeUninstalledApp(context);
            return;
        }
        if (TextUtils.equals(ACTION_UPDATE_PREDEFINED_APP_EXCLUSION_LIST, intent.getAction())) {
            List<String> predefinedList =
                    intent.getStringArrayListExtra(EXTRA_UPDATE_PREDEFINED_APP_EXCLUSION_LIST);
            if (predefinedList == null) {
                return;
            }
            updatePredefinedExclusionList(context, predefinedList);
            return;
        }
        if (TextUtils.equals(ACTION_UPDATE_CARRIER_APP_LIST, intent.getAction())) {
            if (AppBypassSharedPreferenceUtils.isFirstTimeSetBypassToggle(context)) {
                AppBypassSharedPreferenceUtils.setupFirstTimeSetBypassToggle(
                        context, intent.getBooleanExtra(EXTRA_IGNORE_VPN_FOR_CARRIER_APPS, false));
            }
            boolean showNotificationSettings =
                    intent.getBooleanExtra(EXTRA_SHOW_NOTIFICATION_SETTINGS, false);
            AppBypassSharedPreferenceUtils.setShowAppBypassNotification(
                    context, showNotificationSettings);
            List<String> newCarrierApps = intent.getStringArrayListExtra(EXTRA_CARRIER_APP_LIST);
            if (newCarrierApps == null) {
                return;
            }
            ImmutableList<String> previousCarrierApps =
                    AppBypassSharedPreferenceUtils.getCarrierAppList(context);
            updateCarrierAppList(context, newCarrierApps);
            boolean showFirstTimeNotification =
                    intent.getBooleanExtra(EXTRA_SHOW_BYPASS_CARRIER_APP_NOTIFICATION, false);
            Log.d(TAG, "onReceive() showFirstTimeNotification : " + showFirstTimeNotification);
            if (!AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(context)
                    || newCarrierApps.isEmpty()) {
                return;
            }
            if (showFirstTimeNotification
                    || (showNotificationSettings
                            && !AppBypassUtils.isListEqualIgnoreOrder(
                                    newCarrierApps, previousCarrierApps))) {
                new AppBypassNotifier(context).sendVpnBypassSuggestionNotification(newCarrierApps);
            }
            return;
        }
        if (TextUtils.equals(ACTION_NOTIFY_PACKAGE_ADDED, intent.getAction())) {
            String newPackageName = intent.getStringExtra(EXTRA_NEW_PACKAGE_NAME);
            if (!AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(context)
                    || TextUtils.isEmpty(newPackageName)
                    || AppBypassUtils.getAppExclusionList(context).contains(newPackageName)
                    || !AppBypassSharedPreferenceUtils.getCarrierAppList(context)
                            .contains(newPackageName)) {
                return;
            }
            List<String> suggestedList = new ArrayList<>();
            suggestedList.addAll(
                    AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(context));
            suggestedList.add(newPackageName);
            AppBypassSharedPreferenceUtils.setSuggestedBypassList(context, suggestedList);
            if (!AppBypassSharedPreferenceUtils.isShowAppBypassNotification(context)
                    || suggestedList.isEmpty()) {
                return;
            }
            new AppBypassNotifier(context).sendVpnBypassSuggestionNotification(suggestedList);
            return;
        }
        if (TextUtils.equals(ACTION_RESTORE_APP_BYPASS_SETTINGS, intent.getAction())) {
            boolean ignoreForCarrier =
                    intent.getBooleanExtra(EXTRA_IGNORE_VPN_FOR_CARRIER_APPS, false);
            List<String> restoredList = intent.getStringArrayListExtra(EXTRA_APP_BYPASS_LIST);
            Log.d(
                    TAG,
                    "onReceive() is ignore : "
                            + AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(context));
            if (!AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(context)) {
                AppBypassSharedPreferenceUtils.setupFirstTimeSetBypassToggle(
                        context, ignoreForCarrier);
            }
            List<String> currentExclusions =
                    new ArrayList<>(AppBypassUtils.getAppExclusionList(context));
            Log.d(TAG, "onReceive() exclusion list is empty : " + currentExclusions.isEmpty());
            if (currentExclusions.isEmpty()) {
                AppBypassUtils.setAppExclusionList(context, restoredList);
                AppBypassUtils.removeUninstalledApp(context);
            }
        }
    }

    private static void updatePredefinedExclusionList(Context context, List<String> rawList) {
        List<String> systemApps =
                rawList.stream()
                        .filter(pkg -> PackageUtils.isSystemApp(context, pkg))
                        .collect(Collectors.toCollection(ArrayList::new));
        ImmutableList<String> oldPredefined =
                AppBypassSharedPreferenceUtils.getPredefinedExclusionList(context);
        if (AppBypassUtils.isListEqualIgnoreOrder(systemApps, oldPredefined)) {
            return;
        }
        List<String> exclusions = new ArrayList<>(AppBypassUtils.getAppExclusionList(context));
        if (exclusions.isEmpty()) {
            exclusions.addAll(systemApps);
        } else {
            for (String pkg : oldPredefined) {
                if (!systemApps.contains(pkg) && exclusions.contains(pkg)) {
                    exclusions.remove(pkg);
                }
            }
            for (String pkg : systemApps) {
                if (!oldPredefined.contains(pkg) && !exclusions.contains(pkg)) {
                    exclusions.add(pkg);
                }
            }
        }
        AppBypassUtils.setAppExclusionList(context, exclusions);

        List<String> hiddenPredefined = new ArrayList<>();
        PackageManager pm = context.getPackageManager();
        for (String pkg : systemApps) {
            if (!PackageUtils.hasCarIntent(pm, pkg) && !PackageUtils.hasLauncherIntent(pm, pkg)) {
                hiddenPredefined.add(pkg);
            }
        }
        AppBypassSharedPreferenceUtils.setPredefinedExclusionList(context, hiddenPredefined);
    }

    private void updateCarrierAppList(Context context, List<String> newCarrierApps) {
        ImmutableList<String> oldCarrierApps =
                AppBypassSharedPreferenceUtils.getCarrierAppList(context);
        ImmutableList<String> suggestedCandidates =
                getSuggestedBypassingCandidates(context, newCarrierApps);
        if (!AppBypassUtils.isListEqualIgnoreOrder(
                AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(context),
                suggestedCandidates)) {
            AppBypassSharedPreferenceUtils.setSuggestedBypassList(context, suggestedCandidates);
            AppBypassUtils.sendAppBypassSuggestionCountIntent(context, suggestedCandidates.size());
        }
        if (AppBypassUtils.isListEqualIgnoreOrder(newCarrierApps, oldCarrierApps)) {
            return;
        }
        AppBypassSharedPreferenceUtils.setCarrierAppList(context, newCarrierApps);
    }

    private ImmutableList<String> getSuggestedBypassingCandidates(
            Context context, List<String> carrierApps) {
        List<String> exclusionList = AppBypassUtils.getAppExclusionList(context);
        return ImmutableList.copyOf(
                carrierApps.stream()
                        .filter(pkg ->
                                PackageUtils.isExistApp(context, pkg)
                                        && !exclusionList.contains(pkg))
                        .collect(Collectors.toList()));
    }
}
