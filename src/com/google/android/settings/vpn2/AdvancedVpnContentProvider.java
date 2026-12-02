/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.app.admin.DevicePolicyManager;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.net.VpnManager;
import android.os.Bundle;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.overlay.FeatureFactory;
import com.android.settings.vpn2.AdvancedVpnFeatureProvider;

/** Exposes Always-On VPN checks and reset to the Pixel VPN package. */
public class AdvancedVpnContentProvider extends ContentProvider {
    private static final String TAG = AdvancedVpnContentProvider.class.getSimpleName();
    private static final String METHOD_HAS_OTHER_ALWAYS_ON_VPN_ENABLED =
            "hasOtherAlwaysOnVpnEnabled";
    private static final String METHOD_CLEAR_ADVANCED_VPN_ALWAYS_ON = "clearAdvancedVpnAlwaysOn";
    private static final String KEY_HAS_OTHER_ALWAYS_ON_VPN_IN_VM = "hasOtherAlwaysOnVpnInVm";
    private static final String KEY_HAS_OTHER_ALWAYS_ON_VPN_IN_DPM = "hasOtherAlwaysOnVpnInDpm";
    private static final String KEY_ADVANCED_VPN_ALWAYS_ON_CLEARED = "advancedVpnAlwaysOnCleared";

    private AdvancedVpnFeatureProvider mAdvancedVpnFeatureProvider;
    private DevicePolicyManager mDevicePolicyManager;
    private VpnManager mVpnManager;

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        String callingPackage = getCallingPackage();
        if (!TextUtils.equals(
                mAdvancedVpnFeatureProvider.getAdvancedVpnPackageName(), callingPackage)) {
            throw new SecurityException("Unknown caller: " + callingPackage);
        }
        Bundle result = new Bundle();
        switch (method) {
            case METHOD_HAS_OTHER_ALWAYS_ON_VPN_ENABLED:
                result.putBoolean(KEY_HAS_OTHER_ALWAYS_ON_VPN_IN_VM, hasOtherAlwaysOnVpnInVm());
                result.putBoolean(KEY_HAS_OTHER_ALWAYS_ON_VPN_IN_DPM, hasOtherAlwaysOnVpnInDpm());
                return result;
            case METHOD_CLEAR_ADVANCED_VPN_ALWAYS_ON:
                result.putBoolean(KEY_ADVANCED_VPN_ALWAYS_ON_CLEARED, clearAdvancedVpnAlwaysOn());
                return result;
            default:
                throw new IllegalArgumentException("Unknown method: " + method);
        }
    }

    @Override
    public boolean onCreate() {
        mAdvancedVpnFeatureProvider =
                FeatureFactory.getFeatureFactory().getAdvancedVpnFeatureProvider();
        mDevicePolicyManager = getContext().getSystemService(DevicePolicyManager.class);
        mVpnManager = getContext().getSystemService(VpnManager.class);
        return true;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getType(Uri uri) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException();
    }

    @VisibleForTesting
    void setUpDependencyForTest(
            AdvancedVpnFeatureProvider advancedVpnFeatureProvider,
            DevicePolicyManager devicePolicyManager,
            VpnManager vpnManager) {
        mAdvancedVpnFeatureProvider = advancedVpnFeatureProvider;
        mDevicePolicyManager = devicePolicyManager;
        mVpnManager = vpnManager;
    }

    private boolean hasOtherAlwaysOnVpnInVm() {
        String alwaysOnVpnPackage = mVpnManager.getAlwaysOnVpnPackageForUser(UserHandle.myUserId());
        if (TextUtils.isEmpty(alwaysOnVpnPackage) || isAdvancedVpnPackageName(alwaysOnVpnPackage)) {
            return false;
        }
        Log.d(TAG, "has other AlwaysOn Vpn in VM");
        return true;
    }

    private boolean hasOtherAlwaysOnVpnInDpm() {
        String alwaysOnVpnPackage = mDevicePolicyManager.getAlwaysOnVpnPackage();
        if (TextUtils.isEmpty(alwaysOnVpnPackage) || isAdvancedVpnPackageName(alwaysOnVpnPackage)) {
            return false;
        }
        Log.d(TAG, "has other AlwaysOn Vpn in DPM");
        return true;
    }

    private boolean clearAdvancedVpnAlwaysOn() {
        String alwaysOnVpnPackage = mVpnManager.getAlwaysOnVpnPackageForUser(UserHandle.myUserId());
        if (TextUtils.isEmpty(alwaysOnVpnPackage)
                || !isAdvancedVpnPackageName(alwaysOnVpnPackage)) {
            return false;
        }
        mVpnManager.setAlwaysOnVpnPackageForUser(UserHandle.myUserId(), null, false, null);
        Log.d(TAG, "Advanced VPN cleared AlwaysOn");
        return true;
    }

    private boolean isAdvancedVpnPackageName(String packageName) {
        return TextUtils.equals(
                packageName, mAdvancedVpnFeatureProvider.getAdvancedVpnPackageName());
    }
}
