/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.VpnManager;
import android.os.UserHandle;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/** Helper methods for Pixel VPN app bypass management. */
final class AppBypassUtils {
    private static final String TAG = "AppBypassUtils";
    private static final String WILDLIFE_PACKAGE_NAME = "com.google.android.apps.privacy.wildlife";
    private static final String WILDLIFE_SETTINGS_RECEIVER =
            "com.google.android.apps.privacy.wildlife.receiver.WildlifeVpnSettingsReceiver";
    private static final String ACTION_APP_BYPASS_SUGGESTION =
            "com.google.android.apps.privacy.wildlife.ACTION_APP_BYPASS_SUGGESTION";
    private static final String EXTRA_COUNT = "extra_count";

    private AppBypassUtils() {}

    public static List<String> fetchNameListFromInfoList(List<ApplicationInfo> infoList) {
        return infoList.stream()
                .map(info -> info.packageName)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public static String getApplicationLabel(Context context, String packageName) {
        PackageManager pm = context.getPackageManager();
        try {
            return pm.getApplicationLabel(
                            pm.getApplicationInfo(
                                    packageName,
                                    PackageManager.ApplicationInfoFlags.of(
                                            PackageManager.GET_META_DATA)))
                    .toString();
        } catch (PackageManager.NameNotFoundException e) {
            Log.d(TAG, "Unable to get package label " + packageName);
            return "";
        }
    }

    static void removeUninstalledApp(Context context) {
        List<String> exclusionList = getAppExclusionList(context);
        if (exclusionList == null) {
            return;
        }
        List<String> existingApps = new ArrayList<>();
        for (String pkg : exclusionList) {
            if (PackageUtils.isExistApp(context, pkg)) {
                existingApps.add(pkg);
            }
        }
        if (existingApps.containsAll(exclusionList)) {
            return;
        }
        setAppExclusionList(context, existingApps);
    }

    static List<String> getAppExclusionList(Context context) {
        List<String> exclusionList =
                context.getSystemService(VpnManager.class)
                        .getAppExclusionList(context.getUser(), WILDLIFE_PACKAGE_NAME);
        if (exclusionList == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(exclusionList);
    }

    static boolean setAppExclusionList(Context context, List<String> exclusionList) {
        return context.getSystemService(VpnManager.class)
                .setAppExclusionList(context.getUser(), WILDLIFE_PACKAGE_NAME, exclusionList);
    }

    static void sendAppBypassSuggestionCountIntent(Context context, int count) {
        Intent intent =
                new Intent(ACTION_APP_BYPASS_SUGGESTION)
                        .setClassName(WILDLIFE_PACKAGE_NAME, WILDLIFE_SETTINGS_RECEIVER)
                        .putExtra(EXTRA_COUNT, count);
        context.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }

    static boolean isListEqualIgnoreOrder(List<String> list1, List<String> list2) {
        return new HashSet<>(list1).equals(new HashSet<>(list2));
    }
}
