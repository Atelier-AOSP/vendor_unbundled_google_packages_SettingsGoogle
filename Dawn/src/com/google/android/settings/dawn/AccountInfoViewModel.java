/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.android.settingslib.utils.ThreadUtils;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class AccountInfoViewModel extends AndroidViewModel {
    private static final String TAG = "AccountInfoViewModel";

    private List<AccountItem> mAccountCache;
    private final MutableLiveData<Bitmap> mSelectedAccountAvatarBitmap;
    private final MutableLiveData<String> mSelectedAccountName;

    public AccountInfoViewModel(Application application) {
        super(application);
        mSelectedAccountName = new MutableLiveData<>(null);
        mSelectedAccountAvatarBitmap = new MutableLiveData<>(null);
        mAccountCache = new ArrayList<>();
    }

    public LiveData<String> getSelectedAccountName() {
        return mSelectedAccountName;
    }

    public LiveData<Bitmap> getSelectedAccountAvatarBitmap() {
        return mSelectedAccountAvatarBitmap;
    }

    public void fetchAccountAvatar(String accountName) {
        mSelectedAccountName.postValue(accountName);
        if (accountName == null || accountName.isEmpty()) {
            mSelectedAccountAvatarBitmap.postValue(null);
            return;
        }
        Uri cachedUri = findUriInCache(accountName);
        if (cachedUri != null) {
            Log.d(TAG, "Account avatar found in cache.");
            loadBitmapFromUri(cachedUri);
            return;
        }
        Log.d(TAG, "Account avatar not found in cache. Fetching from ContentProvider.");
        AccountAvatarHelper.fetchAllAccountsAsync(
                getApplication().getApplicationContext(),
                new AccountAvatarHelper.OnAccountsLoadedListener() {
                    @Override
                    public void onAccountsLoaded(List<AccountItem> accounts) {
                        mAccountCache = accounts;
                        Uri avatarUri = null;
                        if (accounts != null) {
                            for (AccountItem account : accounts) {
                                if (account.getName().equals(accountName)) {
                                    avatarUri = account.getAvatarUri();
                                    break;
                                }
                            }
                        }
                        if (avatarUri != null) {
                            loadBitmapFromUri(avatarUri);
                        } else {
                            mSelectedAccountAvatarBitmap.postValue(null);
                        }
                    }

                    @Override
                    public void onAccountsLoadFailed(String error) {
                        mAccountCache.clear();
                        mSelectedAccountAvatarBitmap.postValue(null);
                        Log.e(TAG, "onAccountsLoadFailed: " + error);
                    }
                });
    }

    private void loadBitmapFromUri(Uri uri) {
        ThreadUtils.postOnBackgroundThread(() -> {
            Bitmap bitmap = null;
            try (InputStream input =
                    getApplication()
                            .getApplicationContext()
                            .getContentResolver()
                            .openInputStream(uri)) {
                if (input != null) {
                    bitmap = BitmapFactory.decodeStream(input);
                }
            } catch (IOException e) {
                Log.e(TAG, "Error decoding bitmap from URI: " + uri + ", " + e.getMessage());
            }
            mSelectedAccountAvatarBitmap.postValue(bitmap);
        });
    }

    private Uri findUriInCache(String accountName) {
        for (AccountItem account : mAccountCache) {
            if (account.getName().equals(accountName)) {
                return account.getAvatarUri();
            }
        }
        return null;
    }

    public List<AccountItem> getAccountCache() {
        return mAccountCache;
    }

    /** Decodes the avatar on the calling thread. */
    public Bitmap getBitmapFromUri(Uri uri) {
        try (InputStream input =
                getApplication()
                        .getApplicationContext()
                        .getContentResolver()
                        .openInputStream(uri)) {
            if (input == null) {
                return null;
            }
            return BitmapFactory.decodeStream(input);
        } catch (IOException e) {
            Log.e(
                    TAG,
                    "Error decoding bitmap from URI synchronously: "
                            + uri
                            + ", "
                            + e.getMessage());
            return null;
        }
    }
}
