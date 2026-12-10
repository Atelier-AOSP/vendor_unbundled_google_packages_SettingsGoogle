/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import com.android.settingslib.utils.ThreadUtils;

import java.util.ArrayList;
import java.util.List;

public abstract class AccountAvatarHelper {
    private static final String TAG = "AccountAvatarHelper";
    private static final String ACCOUNTS_PROVIDER_URI =
            "content://com.google.android.settings.intelligence.modules.accounts.provider";
    private static final String METHOD_GET_OWNER_ACCOUNTS = "getOwnerAccounts";
    private static final String KEY_RESULT = "result";
    private static final String KEY_DISPLAY_NAMES = "displayNames";

    public interface OnAccountsLoadedListener {
        void onAccountsLoadFailed(String error);

        void onAccountsLoaded(List<AccountItem> accounts);
    }

    public static void fetchAllAccountsAsync(Context context, OnAccountsLoadedListener listener) {
        ThreadUtils.postOnBackgroundThread(() -> fetchAllAccounts(context, listener));
    }

    private static void fetchAllAccounts(Context context, OnAccountsLoadedListener listener) {
        ContentResolver contentResolver = context.getContentResolver();
        Uri uri = Uri.parse(ACCOUNTS_PROVIDER_URI);
        Bundle result;
        try {
            result = contentResolver.call(uri, METHOD_GET_OWNER_ACCOUNTS, null, null);
        } catch (Exception e) {
            Log.e(TAG, "Error calling AccountsProvider: " + e.getMessage());
            if (listener != null) {
                listener.onAccountsLoadFailed(
                        "Unable to load account information：" + e.getMessage());
            }
            return;
        }
        if (result != null) {
            ArrayList<String> names = result.getStringArrayList(KEY_RESULT);
            ArrayList<String> displayNames = result.getStringArrayList(KEY_DISPLAY_NAMES);
            List<AccountItem> accounts = new ArrayList<>();
            if (names != null && !names.isEmpty()) {
                for (int i = 0; i < names.size(); i++) {
                    String name = names.get(i);
                    String displayName =
                            displayNames != null && displayNames.size() > i
                                    ? displayNames.get(i)
                                    : null;
                    String avatarUri = result.getString(name);
                    accounts.add(
                            new AccountItem(
                                    name,
                                    displayName,
                                    avatarUri != null ? Uri.parse(avatarUri) : null));
                }
                Log.d(TAG, "Fetched " + accounts.size() + " accounts.");
                if (listener != null) {
                    listener.onAccountsLoaded(accounts);
                }
            } else {
                Log.d(TAG, "No accounts found.");
                if (listener != null) {
                    listener.onAccountsLoaded(accounts);
                }
            }
        } else {
            Log.e(TAG, "Result bundle from AccountsProvider is null.");
            if (listener != null) {
                listener.onAccountsLoadFailed("Failed to obtain results.");
            }
        }
    }
}
