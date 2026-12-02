/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external;

import android.app.settings.SettingsEnums;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.overlay.FeatureFactory;
import com.android.settings.slices.SliceData;
import com.android.settings.slices.SlicesDatabaseAccessor;
import com.android.settingslib.core.instrumentation.SharedPreferencesLogger;

import com.google.android.settings.support.PsdBundle;
import com.google.android.settings.support.PsdValuesLoader;

/** Lets allowlisted Google apps read and change some settings and device signals. */
public class ExternalSettingsProvider extends ContentProvider {
    private static final String TAG = "ExternalSettingProvider";
    private static final String SETTINGS_USE_EXTERNAL_PROVIDER_API =
            "settings_use_external_provider_api";
    private static final String SETTINGS_USE_PSD_API = "settings_use_psd_api";
    private static final int CODE_SETTINGS_MANAGER = 1;
    private static final int CODE_SETTINGS_SIGNALS = 2;

    static final String AUTHORITY = "com.google.android.settings.external";
    static final String SETTINGS_MANAGER_PATH = "settings_manager";
    static final String SIGNALS_PATH = "signals";

    private SlicesDatabaseAccessor mDatabaseAccessor;
    private UriMatcher mMatcher;

    @Override
    public boolean onCreate() {
        mDatabaseAccessor = new SlicesDatabaseAccessor(getContext());
        return true;
    }

    @Override
    public final void attachInfo(Context context, ProviderInfo info) {
        mMatcher = new UriMatcher(UriMatcher.NO_MATCH);
        mMatcher.addURI(AUTHORITY, SETTINGS_MANAGER_PATH + "/*", CODE_SETTINGS_MANAGER);
        mMatcher.addURI(AUTHORITY, SIGNALS_PATH, CODE_SETTINGS_SIGNALS);
        if (!info.exported) {
            throw new SecurityException("Provider must be exported");
        }
        if (!info.grantUriPermissions) {
            throw new SecurityException("Provider must grantUriPermissions");
        }
        super.attachInfo(context, info);
    }

    @Override
    public final Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        final String callingPackage = verifyPermission();
        switch (mMatcher.match(uri)) {
            case CODE_SETTINGS_MANAGER:
                return querySettings(getContext(), callingPackage, uri);
            case CODE_SETTINGS_SIGNALS:
                return collectDeviceSignals(callingPackage, uri);
            default:
                throw new IllegalArgumentException("Unknown Uri: " + uri);
        }
    }

    @Override
    public final int update(
            Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Update not supported");
    }

    @Override
    public final String getType(Uri uri) {
        throw new UnsupportedOperationException("MIME types not supported");
    }

    @Override
    public final Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Insert not supported");
    }

    @Override
    public final int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Delete not supported");
    }

    @VisibleForTesting
    PsdBundle getPsdBundle(Uri uri) {
        return PsdValuesLoader.makePsdBundle(getContext(), PsdValuesLoader.TYPE_EXTERNAL);
    }

    @VisibleForTesting
    String verifyPermission() throws SecurityException {
        return SignatureVerifier.verifyCallerIsAllowlisted(getContext(), Binder.getCallingUid());
    }

    @VisibleForTesting
    boolean isSignalsApiEnabled() {
        try {
            return Settings.Global.getInt(
                            getContext().getContentResolver(), SETTINGS_USE_PSD_API, 0)
                    != 0;
        } catch (Exception e) {
            Log.w(TAG, "Error reading psd api enabled flag", e);
            return false;
        }
    }

    @VisibleForTesting
    boolean isSettingsAccessApiEnabled() {
        try {
            return Settings.Global.getInt(
                            getContext().getContentResolver(),
                            SETTINGS_USE_EXTERNAL_PROVIDER_API,
                            0)
                    != 0;
        } catch (Exception e) {
            Log.w(TAG, "Error reading settings access api enabled flag", e);
            return false;
        }
    }

    private Cursor querySettings(Context context, String callingPackage, Uri uri) {
        if (!isSettingsAccessApiEnabled()) {
            Log.i(TAG, "Settings API disabled by gservices flag");
            return null;
        }
        final String key = uri.getLastPathSegment();
        final String newValue = ExternalSettingsManager.getNewSettingValueQueryParameter(uri);
        SliceData sliceData = null;
        try {
            sliceData = mDatabaseAccessor.getSliceDataFromKey(key);
        } catch (IllegalStateException e) {
            Log.w(TAG, "Can't find slice key, defaulting to null");
        }
        if (TextUtils.isEmpty(newValue)) {
            return ExternalSettingsManager.getAccessCursorForSpecialSetting(
                    context, callingPackage, key, sliceData);
        }
        return ExternalSettingsManager.getUpdateCursorForSpecialSetting(
                context, callingPackage, key, newValue, sliceData);
    }

    private Cursor collectDeviceSignals(String callingPackage, Uri uri) {
        if (!isSignalsApiEnabled()) {
            Log.i(TAG, "Signals API disabled by gservices flag");
            return null;
        }
        final MatrixCursor cursor =
                new MatrixCursor(ExternalSettingsContract.DEVICE_SIGNALS_COLUMNS);
        final PsdBundle psdBundle = getPsdBundle(uri);
        final String[] keys = psdBundle.getKeys();
        final String[] values = psdBundle.getValues();
        for (int i = 0; i < keys.length; i++) {
            cursor.newRow()
                    .add(ExternalSettingsContract.SIGNAL_KEY, keys[i])
                    .add(ExternalSettingsContract.SIGNAL_VALUE, values[i]);
        }
        FeatureFactory.getFeatureFactory()
                .getMetricsFeatureProvider()
                .action(
                        SettingsEnums.PAGE_UNKNOWN,
                        SettingsEnums.ACTION_SETTINGS_PREFERENCE_CHANGE,
                        SettingsEnums.PAGE_UNKNOWN,
                        SharedPreferencesLogger.buildPrefKey(callingPackage, "/signal"),
                        0);
        return cursor;
    }
}
