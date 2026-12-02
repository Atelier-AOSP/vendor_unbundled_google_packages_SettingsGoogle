/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.retaildemo;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import com.google.common.io.BaseEncoding;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Checks that a locale update comes from the retail demo app while in retail demo mode. */
public class RetailDemoLocaleUpdateController {
    private static final String TAG = RetailDemoLocaleUpdateController.class.getSimpleName();

    private final Context mContext;
    private String mCallingPackage;

    public RetailDemoLocaleUpdateController(Activity activity) {
        this(activity, activity.getCallingPackage());
    }

    public RetailDemoLocaleUpdateController(Context context, String callingPackage) {
        mContext = context;
        mCallingPackage = callingPackage;
    }

    /** Returns whether the device is in demo mode and the caller is the signed retail demo app. */
    public boolean isPassEachCondition() {
        return isRetailDemoMode(mContext) && isRetailDemoAppPackage() && isRetailDemoAppSignature();
    }

    /** Returns whether {@code locales} holds at least one locale. */
    public static boolean checkLocalesUpdatable(LocaleList locales) {
        if (locales == null || locales.isEmpty()) {
            Log.d(TAG, "No locale data.");
            return false;
        }
        return true;
    }

    boolean isDebugBuild() {
        return Build.TYPE.equals("userdebug") || Build.TYPE.equals("eng");
    }

    String getRetailDemoAppPackage(Context context) {
        return getRetailDemoAppData(context, "config_retailDemoPackage");
    }

    String getRetailDemoAppSignature(Context context) {
        return getRetailDemoAppData(context, "config_retailDemoPackageSignature");
    }

    String getAppSignature(Context context, String packageName) {
        try {
            final Signature[] signatures =
                    context.getPackageManager()
                            .getPackageInfo(
                                    packageName,
                                    PackageManager.PackageInfoFlags.of(
                                            PackageManager.GET_SIGNING_CERTIFICATES))
                            .signingInfo
                            .getSigningCertificateHistory();
            if (signatures == null || signatures[0] == null) {
                Log.w(TAG, "No signature file.");
                return "";
            }
            return computeSha256LowerCaseSignature(signatures[0]);
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "PackageManager did not find package name : " + packageName + " / " + e);
        } catch (NoSuchAlgorithmException e) {
            Log.w(TAG, "No algorithm to encode. " + e);
        }
        return "";
    }

    private boolean isRetailDemoAppPackage() {
        if (TextUtils.isEmpty(mCallingPackage)
                || !TextUtils.equals(mCallingPackage, getRetailDemoAppPackage(mContext))) {
            Log.d(TAG, "Wrong caller package name : " + mCallingPackage);
            return false;
        }
        return true;
    }

    private boolean isRetailDemoAppSignature() {
        if (isDebugBuild()) {
            Log.d(TAG, "Is Debug Build, skip checking signature.");
            return true;
        }
        final String appSignature = getAppSignature(mContext, mCallingPackage);
        final String retailDemoAppSignature = getRetailDemoAppSignature(mContext);
        if (retailDemoAppSignature.isEmpty()) {
            Log.w(TAG, "No internal Signature data.");
            return false;
        }
        if (!TextUtils.equals(appSignature, retailDemoAppSignature)) {
            Log.i(TAG, "Wrong signature. : " + appSignature);
            return false;
        }
        return true;
    }

    private static String getRetailDemoAppData(Context context, String name) {
        final Resources res = context.getResources();
        final int resId = res.getIdentifier(name, "string", "android");
        return resId > 0 ? res.getString(resId) : "";
    }

    private static String computeSha256LowerCaseSignature(Signature signature)
            throws NoSuchAlgorithmException {
        final MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(signature.toByteArray());
        return BaseEncoding.base16().lowerCase().encode(digest.digest());
    }

    private static boolean isRetailDemoMode(Context context) {
        if (Settings.Global.getInt(
                        context.getContentResolver(), Settings.Global.DEVICE_DEMO_MODE, 0)
                == 0) {
            Log.d(TAG, "This is not under Retail Demo Mode.");
            return false;
        }
        return true;
    }
}
