/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

public abstract class Utils {
    private static final String TAG = "Utils";
    private static final String BARREL_REQUIRED_DEVICE = "bluejay";
    private static final String BARREL_FORCIBLY_DISABLED = "barrel_forcibly_disabled";
    private static final String FEATURE_PIXEL_EXPERIENCE =
            "com.google.android.feature.PIXEL_EXPERIENCE";
    private static final String FEATURE_PIXEL_TABLET_EXPERIENCE =
            "com.google.android.feature.PIXEL_TABLET_2023_EXPERIENCE";

    static boolean isPixelDevice(Context context) {
        try {
            return context.getPackageManager().hasSystemFeature(FEATURE_PIXEL_EXPERIENCE);
        } catch (Exception e) {
            Log.e(TAG, "isPixelDevice()", e);
            return false;
        }
    }

    static boolean isPixelTabletDevice(Context context) {
        try {
            return context.getPackageManager().hasSystemFeature(FEATURE_PIXEL_TABLET_EXPERIENCE);
        } catch (Exception e) {
            Log.e(TAG, "isPixelTabletDevice()", e);
            return false;
        }
    }

    public static boolean isPreinstalledApp(Context context, String packageName) {
        ApplicationInfo applicationInfo;
        try {
            applicationInfo = context.getPackageManager().getApplicationInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "PackageName not found for " + packageName, e);
            return false;
        }
        if (applicationInfo == null) {
            Log.w(TAG, "PackageName information is null for " + packageName);
            return false;
        }
        return (applicationInfo.flags
                        & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))
                != 0;
    }

    public static boolean isBarrelRequiredDevice(Context context) {
        String device = Build.DEVICE;
        boolean isBarrelForciblyDisabled = isBarrelForciblyDisabled(context);
        Log.d(TAG, "device: " + device + ", isBarrelForciblyDisabled: " + isBarrelForciblyDisabled);
        return TextUtils.equals(BARREL_REQUIRED_DEVICE, device) && !isBarrelForciblyDisabled;
    }

    private static boolean isBarrelForciblyDisabled(Context context) {
        return Settings.Secure.getInt(context.getContentResolver(), BARREL_FORCIBLY_DISABLED, 0)
                == 1;
    }
}
