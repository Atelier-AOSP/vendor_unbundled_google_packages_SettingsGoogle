/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import static android.net.NetworkPolicyManager.POLICY_ALLOW_METERED_BACKGROUND;

import android.content.Context;
import android.net.NetworkPolicyManager;
import android.os.Bundle;
import android.os.UserHandle;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.fuelgauge.BatteryOptimizeUtils;
import com.android.settings.fuelgauge.datasaver.DynamicDenylistManager;
import com.android.settingslib.fuelgauge.BatteryUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Applies the data saver denylist requested through {@link CommandContentProvider}. */
abstract class DataSaverUtils {
    private static final String TAG = "DataSaverUtils";
    private static final String EXTRA_DENYLIST = "extra_denylist";
    private static final String EXTRA_CONTENT_SIZE = "extra_content_size";
    private static final String PACKAGE_NAME_SEPARATOR = ":";

    private static final Object sUidCacheMapLock = new Object();
    private static final ArrayMap<String, Integer> sUidCacheMap = new ArrayMap<>();

    @VisibleForTesting static BatteryOptimizeUtils sTestBatteryOptimizeUtils = null;

    static Bundle setDataSaverDenylist(
            Context context,
            NetworkPolicyManager networkPolicyManager,
            ExecutorService executorService,
            Bundle bundle) {
        final List<String> packageNames = getPackageNameList(bundle);
        if (packageNames == null) {
            return Bundle.EMPTY;
        }
        final Bundle result = new Bundle(1);
        final int size = packageNames.size();
        result.putInt(EXTRA_CONTENT_SIZE, size);
        if (executorService == null || executorService.isShutdown()) {
            Log.w(TAG, "setDataSaverDenylist: ignore invalid ExecutorService");
            return result;
        }
        executorService.execute(() -> {
            final long startTime = System.currentTimeMillis();
            clearUidCacheMap();
            filterPackageNames(context, networkPolicyManager, packageNames.iterator());
            Log.w(
                    TAG,
                    String.format(
                            "setDataSaverDenylist() in %d/ms from %d to %d",
                            System.currentTimeMillis() - startTime, size, packageNames.size()));
            Log.d(TAG, "setDataSaverDenylist: " + packageNames);
            final ArraySet<Integer> uids = new ArraySet<>(packageNames.size());
            packageNames.forEach(packageName -> {
                synchronized (sUidCacheMapLock) {
                    Integer uid = sUidCacheMap.get(packageName);
                    if (uid == null) {
                        final int packageUid = getPackageUid(context, packageName);
                        if (isValidUid(packageUid)) {
                            uid = packageUid;
                        }
                    }
                    if (uid == null) {
                        Log.w(TAG, "setDataSaverDenylist: ignore invalid UID " + packageName);
                        return;
                    }
                    uids.add(uid);
                }
            });
            DynamicDenylistManager.getInstance(context).setDenylist(uids);
            executorService.shutdown();
        });
        return result;
    }

    @VisibleForTesting
    static List<String> getPackageNameList(Bundle bundle) {
        final CharSequence denylist = bundle.getCharSequence(EXTRA_DENYLIST);
        if (denylist == null || denylist.length() == 0) {
            Log.w(TAG, "getPackageNames: ignore invalid denylist");
            return null;
        }
        final String[] packageNames = denylist.toString().split(PACKAGE_NAME_SEPARATOR);
        if (packageNames == null || packageNames.length == 0) {
            Log.w(TAG, "getPackageNames: ignore processed denylist");
            return null;
        }
        final List<String> packageNameList = new ArrayList<>(packageNames.length);
        for (String packageName : packageNames) {
            packageNameList.add(packageName);
        }
        return packageNameList;
    }

    @VisibleForTesting
    static void filterPackageNames(
            Context context, NetworkPolicyManager networkPolicyManager, Iterator<String> iterator) {
        final ArraySet<String> a11yPackageNames = BatteryUtils.getA11yPackageNames(context);
        Log.d(TAG, "a11yPackageNames:" + a11yPackageNames);
        while (iterator.hasNext()) {
            final String packageName = iterator.next();
            if (a11yPackageNames != null && a11yPackageNames.contains(packageName)) {
                iterator.remove();
            } else if (!isValidForDenylistSafety(context, networkPolicyManager, packageName)) {
                iterator.remove();
            }
        }
    }

    private static boolean isValidForDenylistSafety(
            Context context, NetworkPolicyManager networkPolicyManager, String packageName) {
        try {
            return isValidForDenylist(context, networkPolicyManager, packageName);
        } catch (Exception e) {
            Log.e(TAG, "isValidForDenylist() error", e);
            return false;
        }
    }

    private static boolean isValidForDenylist(
            Context context, NetworkPolicyManager networkPolicyManager, String packageName) {
        final int uid = getPackageUid(context, packageName);
        if (!isValidUid(uid) || !UserHandle.isApp(uid)) {
            return false;
        }
        if (networkPolicyManager.getUidPolicy(uid) == POLICY_ALLOW_METERED_BACKGROUND) {
            Log.w(TAG, packageName + ": POLICY_ALLOW_METERED_BACKGROUND");
            return false;
        }
        final BatteryOptimizeUtils batteryOptimizeUtils =
                sTestBatteryOptimizeUtils != null
                        ? sTestBatteryOptimizeUtils
                        : new BatteryOptimizeUtils(context, uid, packageName);
        if (batteryOptimizeUtils.isSystemOrDefaultApp()) {
            Log.w(TAG, packageName + ": ignore isSystemOrDefaultApp()");
            return false;
        }
        if (batteryOptimizeUtils.getAppOptimizationMode()
                == BatteryOptimizeUtils.MODE_UNRESTRICTED) {
            Log.w(TAG, packageName + ": ignore MODE_UNRESTRICTED");
            return false;
        }
        return true;
    }

    private static boolean isValidUid(int uid) {
        return uid != com.android.settings.fuelgauge.BatteryUtils.UID_NULL
                && uid != com.android.settings.fuelgauge.BatteryUtils.UID_ZERO;
    }

    private static void clearUidCacheMap() {
        synchronized (sUidCacheMapLock) {
            sUidCacheMap.clear();
        }
    }

    private static int getPackageUid(Context context, String packageName) {
        synchronized (sUidCacheMapLock) {
            final Integer cachedUid = sUidCacheMap.get(packageName);
            if (cachedUid != null) {
                return cachedUid;
            }
            final int uid =
                    com.android.settings.fuelgauge.BatteryUtils.getInstance(context)
                            .getPackageUid(packageName);
            sUidCacheMap.put(packageName, uid);
            return uid;
        }
    }
}
