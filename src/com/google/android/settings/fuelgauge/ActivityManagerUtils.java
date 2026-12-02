/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import com.android.settingslib.fuelgauge.PowerAllowlistBackend;

import java.util.ArrayList;
import java.util.List;

/** Stops or trims the given apps for {@link CommandContentProvider}. */
abstract class ActivityManagerUtils {
    private static final String TAG = "ActivityManagerUtils";
    private static final String RESTRICTION_SUBREASON_LONG_WAKELOCK = "long_wakelock";

    static final String EXTRA_PACKAGE_NAMES = "package_names";
    static final String EXTRA_UIDS = "uids";

    static void forceStopPackages(Context context, Bundle bundle) {
        forceStopPackages(context, bundle, PowerAllowlistBackend.getInstance(context));
    }

    static void forceStopPackages(
            Context context, Bundle bundle, PowerAllowlistBackend powerAllowlistBackend) {
        if (bundle == null) {
            Log.d(TAG, "forceStopPackages: ignore from null bundle");
            return;
        }
        final ArrayList<String> packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES);
        final ArrayList<Integer> uids = bundle.getIntegerArrayList(EXTRA_UIDS);
        if (!isDataValid(packageNames, uids)) {
            Log.d(TAG, "forceStopPackages: ignore from packageNames or uids are empty or mismatch");
            return;
        }
        final ActivityManager activityManager = context.getSystemService(ActivityManager.class);
        powerAllowlistBackend.refreshList();
        for (int i = 0; i < packageNames.size(); i++) {
            final String packageName = packageNames.get(i);
            final int uid = uids.get(i);
            if (powerAllowlistBackend.isAllowlisted(packageName, uid)) {
                Log.d(
                        TAG,
                        "Bypassed force stop package: "
                                + packageName
                                + " because it is in allowlist");
                continue;
            }
            Log.d(TAG, "forceStopPackages: " + packageName + ", uid: " + uid);
            try {
                activityManager.noteAppRestrictionEnabled(
                        packageName,
                        uid,
                        ActivityManager.RESTRICTION_LEVEL_FORCE_STOPPED,
                        /* enabled= */ true,
                        ActivityManager.RESTRICTION_REASON_SYSTEM_HEALTH,
                        RESTRICTION_SUBREASON_LONG_WAKELOCK,
                        ActivityManager.RESTRICTION_SOURCE_SYSTEM,
                        /* threshold= */ 0L);
                activityManager.forceStopPackage(packageName);
            } catch (RuntimeException e) {
                Log.d(TAG, "Failed to force stop package: " + packageName);
            }
        }
    }

    static void killBackgroundProcesses(Context context, Bundle bundle) {
        killBackgroundProcesses(context, bundle, PowerAllowlistBackend.getInstance(context));
    }

    static void killBackgroundProcesses(
            Context context, Bundle bundle, PowerAllowlistBackend powerAllowlistBackend) {
        if (bundle == null) {
            Log.d(TAG, "killBackgroundProcesses: ignore from null bundle");
            return;
        }
        final ArrayList<String> packageNames = bundle.getStringArrayList(EXTRA_PACKAGE_NAMES);
        final ArrayList<Integer> uids = bundle.getIntegerArrayList(EXTRA_UIDS);
        if (!isDataValid(packageNames, uids)) {
            Log.d(
                    TAG,
                    "killBackgroundProcesses: ignore from packageNames or uids are empty or"
                            + " mismatch");
            return;
        }
        final ActivityManager activityManager = context.getSystemService(ActivityManager.class);
        powerAllowlistBackend.refreshList();
        for (int i = 0; i < packageNames.size(); i++) {
            final String packageName = packageNames.get(i);
            if (powerAllowlistBackend.isAllowlisted(packageName, uids.get(i))) {
                Log.d(
                        TAG,
                        "Bypassed kill background process: "
                                + packageName
                                + " because it is in allowlist");
                continue;
            }
            Log.d(TAG, "killBackgroundProcesses: " + packageName);
            try {
                activityManager.killBackgroundProcesses(packageName);
            } catch (RuntimeException e) {
                Log.d(TAG, "Failed to kill background process: " + packageName);
            }
        }
    }

    private static boolean isDataValid(List<String> packageNames, List<Integer> uids) {
        return packageNames != null
                && uids != null
                && !packageNames.isEmpty()
                && packageNames.size() == uids.size();
    }
}
