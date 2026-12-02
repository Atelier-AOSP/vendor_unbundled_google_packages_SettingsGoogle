/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import com.google.android.settings.R;
import com.google.common.collect.ImmutableSet;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Set;

/** Lets Settings Intelligence and the sound picker read and change vibration settings. */
public class VibrationContentProvider extends ContentProvider {
    private static final String TAG = "VibrationContentProvider";

    private static final String METHOD_GET_VIBRATION_INTENSITY = "get_vibration_intensity";
    private static final String METHOD_SET_VIBRATION_INTENSITY = "set_vibration_intensity";
    private static final String METHOD_GET_ADAPTIVE_VIBRATION_AVAILABILITY =
            "get_adaptive_vibration_availability";
    private static final String METHOD_SET_ADAPTIVE_VIBRATION_CHECKED =
            "set_adaptive_vibration_checked";

    private static final int DEFAULT_SUPPORTED_VIBRATION_INTENSITY = 1;

    private Set<String> mAllowedPackage;
    private int mSupportedVibrationIntensity = DEFAULT_SUPPORTED_VIBRATION_INTENSITY;

    @Override
    public boolean onCreate() {
        mAllowedPackage = getAllowedPackages();
        mSupportedVibrationIntensity = getSupportedVibrationIntensity();
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (method == null || method.isEmpty()) {
            Log.w(TAG, "Invalid method:" + method + ", abort!");
            return null;
        }
        if (!isAllowedApplication()) {
            Log.w(TAG, "Unsupported caller:" + getCallingPackageWrapper() + ", abort!");
            return null;
        }
        final Context context = getContext().getApplicationContext();
        switch (method) {
            case METHOD_GET_VIBRATION_INTENSITY:
                return VibrationUtils.getVibrationIntensityBundle(
                        context, extras, mSupportedVibrationIntensity);
            case METHOD_SET_VIBRATION_INTENSITY:
                return VibrationUtils.setVibrationIntensityBundle(
                        context, extras, mSupportedVibrationIntensity);
            case METHOD_GET_ADAPTIVE_VIBRATION_AVAILABILITY:
                return VibrationUtils.getAdaptiveVibrationAvailableBundle(context);
            case METHOD_SET_ADAPTIVE_VIBRATION_CHECKED:
                return VibrationUtils.setAdaptiveVibrationChecked(context, extras);
            default:
                return null;
        }
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        Log.w(TAG, "Invalid query() operation from " + getCallingPackageWrapper());
        return null;
    }

    @Override
    public String getType(Uri uri) {
        Log.w(TAG, "Invalid getType() operation from " + getCallingPackageWrapper());
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        Log.w(TAG, "Invalid insert() operation from " + getCallingPackageWrapper());
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        Log.w(TAG, "Invalid delete() operation from " + getCallingPackageWrapper());
        return -1;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        Log.w(TAG, "Invalid update() operation from " + getCallingPackageWrapper());
        return -1;
    }

    @Override
    public void dump(FileDescriptor fd, PrintWriter writer, String[] args) {
        writer.println("VibrationContentProvider Dump:");
        writer.println("  mSupportedVibrationIntensity=" + mSupportedVibrationIntensity);
        writer.println("  mAllowedPackage=" + mAllowedPackage);
        writer.println();
        VibrationUtils.dumpHistory(writer, getContext());
    }

    String getCallingPackageWrapper() {
        return getCallingPackage();
    }

    private Set<String> getAllowedPackages() {
        final Resources res = getContext().getResources();
        return ImmutableSet.of(
                res.getString(R.string.config_system_intelligence_package_name),
                res.getString(R.string.config_soundpicker_package_name));
    }

    private boolean isAllowedApplication() {
        final String callingPackage = getCallingPackageWrapper();
        if (TextUtils.isEmpty(callingPackage) || mAllowedPackage.isEmpty()) {
            Log.w(
                    TAG,
                    "Invalid op, callingPackage:"
                            + callingPackage
                            + ", allowedPackage:"
                            + mAllowedPackage);
            return false;
        }
        return mAllowedPackage.contains(callingPackage);
    }

    private int getSupportedVibrationIntensity() {
        final Context context = getContext();
        if (context == null) {
            Log.e(TAG, "Context is null in onCreate, cannot load config.");
            return DEFAULT_SUPPORTED_VIBRATION_INTENSITY;
        }
        try {
            return context.getResources()
                    .getInteger(
                            com.android.settings.R.integer
                                    .config_vibration_supported_intensity_levels);
        } catch (Resources.NotFoundException e) {
            Log.e(TAG, "Resource not found.", e);
            return DEFAULT_SUPPORTED_VIBRATION_INTENSITY;
        }
    }
}
