/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.util.Log;

import java.util.List;

/** Package lookup helpers for VPN app bypass. */
final class PackageUtils {
    private static final String TAG = "PackageUtils";

    private PackageUtils() {}

    static boolean isExistApp(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static boolean isSystemApp(Context context, String packageName) {
        PackageManager packageManager = context.getPackageManager();
        try {
            return packageManager
                    .getPackageInfo(packageName, PackageManager.GET_META_DATA)
                    .applicationInfo
                    .isSystemApp();
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, e.getMessage());
            return false;
        }
    }

    static boolean hasLauncherIntent(PackageManager packageManager, String packageName) {
        Intent intent =
                new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setPackage(packageName);
        List<ResolveInfo> activities = packageManager.queryIntentActivities(intent, 0);
        return activities != null && !activities.isEmpty();
    }

    static boolean hasCarIntent(PackageManager packageManager, String packageName) {
        Intent intent =
                new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_CAR_MODE)
                        .addCategory(Intent.CATEGORY_DEFAULT)
                        .addCategory(Intent.CATEGORY_CAR_DOCK)
                        .setPackage(packageName);
        List<ResolveInfo> activities = packageManager.queryIntentActivities(intent, 0);
        return activities != null && !activities.isEmpty();
    }
}
