/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.Manifest;
import android.accounts.Account;
import android.accounts.AccountManager;
import android.accounts.AuthenticatorDescription;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.location.LocationManager;
import android.net.Uri;
import android.util.Log;

import androidx.core.content.pm.PackageInfoCompat;

public abstract class OnboardingUtils {
    private static final String TAG = "OnboardingUtils";
    static final String ACCOUNT_TYPE_GOOGLE = "com.google";
    static final String SETTINGS_INTELLIGENCE_PACKAGE = "com.google.android.settings.intelligence";
    static final String ACTION_TRANSIT_ONBOARDING =
            "com.google.android.settings.intelligence.action.TRANSIT_ONBOARDING";
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";
    private static final String WALLET_PACKAGE = "com.google.android.apps.walletnfcrel";
    private static final String WALLET_DEV_PACKAGE = "com.google.commerce.tapandpay.dev";
    private static final long MIN_WALLET_TRANSIT_VERSION = 932922712L;
    private static final String WALLET_TRANSIT_URL = "https://wallet.google.com/gw/app/transit";
    private static final String WALLET_TRANSIT_PATH = "wallet.google.com/gw/app/transit";
    private static final String MARKET_DETAILS_URI = "market://details";
    private static final String PLAY_STORE_DETAILS_URL =
            "https://play.google.com/store/apps/details";

    private static Account sActiveAccount;

    public static int getActiveAccountIndex(Context context) {
        Account[] accounts = getAccounts(context);
        for (int i = 0; i < accounts.length; i++) {
            if (sActiveAccount != null && accounts[i].name.equals(sActiveAccount.name)) {
                return i;
            }
        }
        return 0;
    }

    public static void setActiveAccount(Context context, int index) {
        Account[] accounts = getAccounts(context);
        if (accounts == null || accounts.length <= index) {
            return;
        }
        setActiveAccount(accounts[index]);
    }

    public static void setActiveAccount(Account account) {
        sActiveAccount = account;
    }

    public static Account getActiveAccount(Context context) {
        if (sActiveAccount == null) {
            Account[] accounts = getAccounts(context);
            if (accounts.length > 0) {
                sActiveAccount = accounts[0];
            }
        }
        return sActiveAccount;
    }

    public static Account[] getAccounts(Context context) {
        return AccountManager.get(context).getAccountsByType(ACCOUNT_TYPE_GOOGLE);
    }

    public static String[] getAccountsName(Context context) {
        Account[] accounts = getAccounts(context);
        if (accounts == null || accounts.length <= 0) {
            return null;
        }
        String[] names = new String[accounts.length];
        for (int i = 0; i < accounts.length; i++) {
            names[i] = accounts[i].name;
        }
        return names;
    }

    public static Drawable getIconForAccount(Account account, Context context) {
        AuthenticatorDescription[] authenticatorTypes =
                AccountManager.get(context).getAuthenticatorTypes();
        PackageManager packageManager = context.getPackageManager();
        for (AuthenticatorDescription description : authenticatorTypes) {
            if (description.type.equals(account.type)) {
                return packageManager.getDrawable(
                        description.packageName, description.iconId, null);
            }
        }
        return null;
    }

    public static boolean isMapsInstalled(Context context) {
        if (context == null) {
            return false;
        }
        try {
            context.getPackageManager().getPackageInfo(MAPS_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean hasBackgroundLocationPermission(Context context) {
        if (isMapsInstalled(context)) {
            return context.getPackageManager()
                            .checkPermission(
                                    Manifest.permission.ACCESS_BACKGROUND_LOCATION, MAPS_PACKAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
        Log.i(TAG, "Maps isn't installed");
        return false;
    }

    public static boolean hasFineLocationPermission(Context context) {
        if (isMapsInstalled(context)) {
            return context.getPackageManager()
                            .checkPermission(Manifest.permission.ACCESS_FINE_LOCATION, MAPS_PACKAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
        Log.i(TAG, "Maps isn't installed");
        return false;
    }

    public static boolean isLocationEnabled(Context context) {
        return context.getSystemService(LocationManager.class).isLocationEnabled();
    }

    public static void resetActiveAccount() {
        sActiveAccount = null;
    }

    public static Intent createWalletIntent(Context context) {
        String walletPackageName = getWalletPackageName(context);
        Long walletPackageVersion =
                walletPackageName != null ? getPackageVersion(context, walletPackageName) : null;
        Log.d(TAG, "createWalletIntent, walletPackageVersion: " + walletPackageVersion);
        if (walletPackageVersion == null || walletPackageVersion < MIN_WALLET_TRANSIT_VERSION) {
            return createPlayStoreIntent(context, walletPackageName);
        }
        return new Intent(Intent.ACTION_VIEW, Uri.parse(WALLET_TRANSIT_URL));
    }

    private static Intent createPlayStoreIntent(Context context, String packageName) {
        Intent intent =
                new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(MARKET_DETAILS_URI)
                                .buildUpon()
                                .appendQueryParameter(
                                        "id", packageName != null ? packageName : WALLET_PACKAGE)
                                .appendQueryParameter("url", WALLET_TRANSIT_PATH)
                                .build());
        if (context.getPackageManager().resolveActivity(intent, 0) != null) {
            return intent;
        }
        Log.d(TAG, "createPlayStoreIntent, no Play Store, returning web intent");
        return new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(PLAY_STORE_DETAILS_URL)
                        .buildUpon()
                        .appendQueryParameter(
                                "id", packageName != null ? packageName : WALLET_PACKAGE)
                        .build());
    }

    private static String getWalletPackageName(Context context) {
        if (checkIfPackageExists(WALLET_PACKAGE, context)) {
            return WALLET_PACKAGE;
        }
        if (checkIfPackageExists(WALLET_DEV_PACKAGE, context)) {
            return WALLET_DEV_PACKAGE;
        }
        return null;
    }

    private static boolean checkIfPackageExists(String packageName, Context context) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Package " + packageName + " not found.", e);
            return false;
        }
    }

    private static long getPackageVersion(Context context, String packageName) {
        if (packageName == null) {
            return 0L;
        }
        try {
            return PackageInfoCompat.getLongVersionCode(
                    context.getPackageManager().getPackageInfo(packageName, 0));
        } catch (PackageManager.NameNotFoundException e) {
            return 0L;
        }
    }

    public static boolean isTransitOnboardingActivityAvailable(Context context) {
        if (context == null) {
            return false;
        }
        Intent intent = new Intent(ACTION_TRANSIT_ONBOARDING);
        intent.setPackage(SETTINGS_INTELLIGENCE_PACKAGE);
        return intent.resolveActivity(context.getPackageManager()) != null;
    }

    /**
     * The refreshed (V2) onboarding is used when SettingsIntelligence can run the transit step.
     */
    public static boolean isUiRefreshV2Enabled(Context context) {
        return isTransitOnboardingActivityAvailable(context);
    }
}
