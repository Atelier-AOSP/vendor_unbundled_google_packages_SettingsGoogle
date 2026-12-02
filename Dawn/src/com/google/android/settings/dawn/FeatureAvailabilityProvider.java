/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FeatureAvailabilityProvider extends ContentProvider {
    private static final String TAG = "FeatureAvailabilityProvider";
    private static final String METHOD_IS_FEATURE_AVAILABLE = "isFeatureAvailable";
    private static final String KEY_IS_AVAILABLE = "isAvailable";
    private static final String SETTINGS_INTELLIGENCE_PACKAGE =
            "com.google.android.settings.intelligence";
    private static final String DATA_ACCESS_SERVICE =
            "com.google.android.settings.intelligence.modules.transit.service.DataAccessService";

    private List<String> mAllowedPackages = Collections.emptyList();

    @Override
    public boolean onCreate() {
        Context context = getContext();
        if (context == null) {
            return true;
        }
        try {
            mAllowedPackages =
                    Arrays.asList(
                            context.getResources().getStringArray(R.array.onboarding_allow_list));
            Log.d(TAG, "Loaded allowed packages from config: " + mAllowedPackages.size());
        } catch (Exception e) {
            Log.e(TAG, "Failed to load package allow list", e);
        }
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (!isCallerAllowed()) {
            Log.e(TAG, "Security Alert: Unauthorized call from: " + getCallingPackage());
            return null;
        }
        if (!METHOD_IS_FEATURE_AVAILABLE.equals(method)) {
            return null;
        }
        Log.d(TAG, "API called: " + method);
        boolean isServiceAvailable = isServiceAvailable();
        boolean isActivityResolvable = isActivityResolvable();
        boolean isAvailable = isServiceAvailable && isActivityResolvable;
        Log.d(
                TAG,
                "Check Result -> Service: "
                        + isServiceAvailable
                        + ", Activity: "
                        + isActivityResolvable
                        + " => Final Result: "
                        + isAvailable);
        Bundle result = new Bundle();
        result.putBoolean(KEY_IS_AVAILABLE, isAvailable);
        return result;
    }

    private boolean isCallerAllowed() {
        String callingPackage = getCallingPackage();
        if (callingPackage == null) {
            Log.w(TAG, "Caller is unknown. Rejecting.");
            return false;
        }
        boolean isAllowed = mAllowedPackages.contains(callingPackage);
        if (!isAllowed) {
            Log.v(TAG, "Caller " + callingPackage + " is NOT in the allowlist.");
        }
        return isAllowed;
    }

    private boolean isServiceAvailable() {
        if (getContext() == null) {
            return false;
        }
        PackageManager packageManager = getContext().getPackageManager();
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(SETTINGS_INTELLIGENCE_PACKAGE, DATA_ACCESS_SERVICE));
        return packageManager.resolveService(intent, 0) != null;
    }

    private boolean isActivityResolvable() {
        if (getContext() == null) {
            return false;
        }
        PackageManager packageManager = getContext().getPackageManager();
        Intent intent = new Intent(OnboardingSettingsActivity.ACTION_ONBOARDING);
        intent.setPackage(getContext().getPackageName());
        return packageManager.resolveActivity(intent, 0) != null;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
