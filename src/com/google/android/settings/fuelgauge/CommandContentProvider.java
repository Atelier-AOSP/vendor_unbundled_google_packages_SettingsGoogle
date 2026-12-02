/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.net.NetworkPolicyManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.fuelgauge.batteryusage.DatabaseUtils;
import com.android.settings.fuelgauge.datasaver.DynamicDenylistManager;
import com.android.settingslib.fuelgauge.BatteryUtils;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.concurrent.Executors;

/** Lets the Device Health Services app tune battery and data saver behavior. */
public class CommandContentProvider extends ContentProvider {
    private static final String TAG = "CommandContentProvider";
    private static final String TURBO_PACKAGE_NAME = "com.google.android.apps.turbo";
    private static final int BATTERY_USAGE_DATA_CODE = 1;

    private static final String METHOD_UPDATE_DEVICE_CONFIG = "update_device_config";
    private static final String METHOD_SET_DATASAVER_DENYLIST = "set_datasaver_denylist";
    private static final String METHOD_CLEAR_DATASAVER_DENYLIST = "clear_datasaver_denylist";
    private static final String METHOD_UPDATE_BATTERY_OPTIMIZATION_MODE =
            "update_battery_optimization_mode";
    private static final String METHOD_GET_BATTERY_OPTIMIZATION_MODE =
            "get_battery_optimization_mode";
    private static final String METHOD_FORCE_STOP_PACKAGES = "force_stop_packages";
    private static final String METHOD_KILL_BACKGROUND_PROCESSES = "kill_background_processes";
    private static final String METHOD_SET_APP_STANDBY_BUCKET = "set_app_standby_bucket";
    private static final String METHOD_SET_APP_INACTIVE = "set_app_inactive";

    static final String AUTHORITY = "com.android.settings.fuelgauge.provider.command";

    private static final UriMatcher sUriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        // Battery usage paths forwarded to the AOSP battery usage provider.
        sUriMatcher.addURI(
                AUTHORITY, DatabaseUtils.LAST_FULL_CHARGE_TIMESTAMP_PATH, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(AUTHORITY, DatabaseUtils.BATTERY_EVENT_TABLE, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(
                AUTHORITY, DatabaseUtils.BATTERY_USAGE_SLOT_TABLE, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(
                AUTHORITY,
                DatabaseUtils.BATTERY_USAGE_SLOT_BEFORE_TIMESTAMP_MS_TABLE,
                BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(AUTHORITY, DatabaseUtils.APP_USAGE_EVENT_TABLE, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(
                AUTHORITY, DatabaseUtils.APP_USAGE_LATEST_TIMESTAMP_PATH, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(AUTHORITY, DatabaseUtils.BATTERY_STATE_TABLE, BATTERY_USAGE_DATA_CODE);
        sUriMatcher.addURI(
                AUTHORITY,
                DatabaseUtils.BATTERY_STATE_LATEST_TIMESTAMP_PATH,
                BATTERY_USAGE_DATA_CODE);
    }

    private AppStandbyUtils mAppStandbyUtils;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (method == null || method.isEmpty() || extras == null) {
            return Bundle.EMPTY;
        }
        if (UserHandle.myUserId() != UserHandle.USER_SYSTEM) {
            Log.w(TAG, "call: ignore non-system users for ".concat(method));
            return Bundle.EMPTY;
        }
        Log.d(TAG, "method: ".concat(method));
        if (!isCalledFromTurbo()) {
            Log.w(TAG, "caller is invalid from " + getCallingPackageNonFinal());
            return null;
        }
        final Context context = getContext().getApplicationContext();
        if (METHOD_UPDATE_DEVICE_CONFIG.equals(method)) {
            return CommandUtils.injectCommand(extras);
        } else if (METHOD_SET_DATASAVER_DENYLIST.equals(method)) {
            return DataSaverUtils.setDataSaverDenylist(
                    context,
                    NetworkPolicyManager.from(context),
                    Executors.newSingleThreadExecutor(),
                    extras);
        } else if (METHOD_CLEAR_DATASAVER_DENYLIST.equals(method)) {
            DynamicDenylistManager.getInstance(context)
                    .resetDenylistIfNeeded(/* packageName= */ null, /* force= */ true);
        } else if (METHOD_UPDATE_BATTERY_OPTIMIZATION_MODE.equals(method)) {
            BatteryOptimizationModeUtils.updateBatteryOptimizationMode(context, extras);
        } else if (METHOD_GET_BATTERY_OPTIMIZATION_MODE.equals(method)) {
            return BatteryOptimizationModeUtils.getBatteryOptimizationMode(context, extras);
        } else if (METHOD_FORCE_STOP_PACKAGES.equals(method)) {
            ActivityManagerUtils.forceStopPackages(context, extras);
        } else if (METHOD_KILL_BACKGROUND_PROCESSES.equals(method)) {
            ActivityManagerUtils.killBackgroundProcesses(context, extras);
        } else if (METHOD_SET_APP_STANDBY_BUCKET.equals(method)) {
            getAppStandbyUtils(context).setAppStandbyBucket(context, extras);
        } else if (METHOD_SET_APP_INACTIVE.equals(method)) {
            getAppStandbyUtils(context).setAppInactive(context, extras);
        }
        return null;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        if (sUriMatcher.match(uri) != BATTERY_USAGE_DATA_CODE) {
            Log.w(TAG, "unknown URI: " + uri + " from " + getCallingPackageNonFinal());
            return null;
        }
        if (!isCalledFromTurbo()) {
            Log.w(TAG, "caller is invalid from " + getCallingPackageNonFinal());
            return null;
        }
        final Uri.Builder builder =
                new Uri.Builder().scheme("content").authority(DatabaseUtils.AUTHORITY);
        for (String pathSegment : uri.getPathSegments()) {
            builder.appendPath(pathSegment);
        }
        for (String name : uri.getQueryParameterNames()) {
            builder.appendQueryParameter(name, uri.getQueryParameter(name));
        }
        return DatabaseUtils.getParentContext(getContext())
                .getContentResolver()
                .query(builder.build(), null, null, null);
    }

    @Override
    public String getType(Uri uri) {
        Log.w(TAG, "unsupported getType() from " + getCallingPackageNonFinal());
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        Log.w(TAG, "unsupported insert() from " + getCallingPackageNonFinal());
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        Log.w(TAG, "unsupported delete() from " + getCallingPackageNonFinal());
        return -1;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        Log.w(TAG, "unsupported update() from " + getCallingPackageNonFinal());
        return -1;
    }

    @Override
    public void dump(FileDescriptor fd, PrintWriter writer, String[] args) {
        if (BatteryUtils.isAdditionalProfile(getContext())) {
            return;
        }
        DynamicDenylistManager.getInstance(getContext()).dump(writer);
    }

    @VisibleForTesting
    String getCallingPackageNonFinal() {
        return getCallingPackage();
    }

    private synchronized AppStandbyUtils getAppStandbyUtils(Context context) {
        if (mAppStandbyUtils == null) {
            mAppStandbyUtils = new AppStandbyUtils(context);
        }
        return mAppStandbyUtils;
    }

    private boolean isCalledFromTurbo() {
        final String callingPackage = getCallingPackageNonFinal();
        Log.d(TAG, "callerPackage: " + callingPackage);
        return TURBO_PACKAGE_NAME.equals(callingPackage)
                && Utils.isPreinstalledApp(getContext(), callingPackage);
    }
}
