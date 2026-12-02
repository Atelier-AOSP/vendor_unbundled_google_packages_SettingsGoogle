/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.app.admin.DevicePolicyManager;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.UserManager;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.R;
import com.android.settings.fuelgauge.batteryusage.BatteryUsageSlot;
import com.android.settings.fuelgauge.batteryusage.ConvertUtils;
import com.android.settings.fuelgauge.batteryusage.DatabaseUtils;
import com.android.settings.fuelgauge.batteryusage.db.BatteryUsageSlotEntity;

import com.google.android.settings.experiments.PhenotypeProxy;

import java.util.Collections;
import java.util.List;

/** Serves the battery usage of the calling user to device management apps. */
public class EnterpriseContentProvider extends ContentProvider {
    private static final String TAG = "EnterpriseContentProvider";
    private static final String AUTHORITY = "com.android.settings.fuelgauge.battery_usage_state";
    private static final String BATTERY_USAGE_PATH = "BatteryUsage";
    private static final int BATTERY_USAGE_CODE = 1;
    private static final String DEFAULT_ALLOWED_PACKAGE_NAME = "com.ipcmobile.batteryiq";

    private static final UriMatcher sUriMatcher = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        sUriMatcher.addURI(AUTHORITY, BATTERY_USAGE_PATH, BATTERY_USAGE_CODE);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        if (!verifyCaller()) {
            Log.e(TAG, "invalid caller");
            return null;
        }
        Log.d(TAG, "query from URI: " + uri);
        if (uri == null || sUriMatcher.match(uri) != BATTERY_USAGE_CODE) {
            Log.e(TAG, "unknown URI: " + uri);
            return null;
        }
        final Context parentContext = DatabaseUtils.getParentContext(getContext());
        final Uri batteryUsageSlotUri =
                new Uri.Builder()
                        .scheme("content")
                        .authority(DatabaseUtils.AUTHORITY)
                        .appendPath(DatabaseUtils.BATTERY_USAGE_SLOT_TABLE)
                        .appendQueryParameter(
                                DatabaseUtils.QUERY_KEY_TIMESTAMP_MS,
                                Long.toString(getLastFullChargeTimestamp(parentContext)))
                        .build();
        try (Cursor cursor =
                parentContext.getContentResolver().query(batteryUsageSlotUri, null, null, null)) {
            if (cursor == null) {
                Log.e(TAG, "null cursor");
                return null;
            }
            final MatrixCursor matrixCursor = new MatrixCursor(cursor.getColumnNames());
            final int userId = getContext().getUserId();
            while (cursor.moveToNext()) {
                matrixCursor.addRow(filterCursorRowByUserId(cursor, userId));
            }
            return matrixCursor;
        }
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
    BatteryUsageSlot filterBatteryUsageSlotByUserId(BatteryUsageSlot batteryUsageSlot, int userId) {
        if (batteryUsageSlot == null) {
            Log.w(TAG, "filterBatteryUsageSlotByUserId() null BatteryUsageSlot");
            return BatteryUsageSlot.getDefaultInstance();
        }
        final BatteryUsageSlot.Builder builder = batteryUsageSlot.toBuilder().clearAppUsage();
        batteryUsageSlot.getAppUsageList().stream()
                .filter(appUsage -> appUsage.getUserId() == userId)
                .forEach(builder::addAppUsage);
        return builder.build();
    }

    @VisibleForTesting
    String getCallingPackageNonFinal() {
        return getCallingPackage();
    }

    @VisibleForTesting
    boolean verifyManagedProfile() {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                getContext(),
                getContext().getString(R.string.config_settingsintelligence_package_name),
                "BatteryUsage__is_managed_profile_verification_enabled",
                true);
    }

    @VisibleForTesting
    boolean verifyAllowlist() {
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                getContext(),
                getContext().getString(R.string.config_settingsintelligence_package_name),
                "BatteryUsage__is_allowlist_verification_enabled",
                true);
    }

    @VisibleForTesting
    List<String> getBatteryUsageAllowlist() {
        return PhenotypeProxy.getStringListFlagByPackageAndKey(
                getContext(),
                getContext().getString(R.string.config_settingsintelligence_package_name),
                "BatteryUsage__allowlist_access_battery_usage_data",
                Collections.emptyList());
    }

    private Object[] filterCursorRowByUserId(Cursor cursor, int userId) {
        final long id = cursor.getLong(0);
        final long timestamp =
                cursor.getLong(cursor.getColumnIndexOrThrow(BatteryUsageSlotEntity.KEY_TIMESTAMP));
        final BatteryUsageSlot batteryUsageSlot =
                filterBatteryUsageSlotByUserId(
                        ConvertUtils.convertToBatteryUsageSlot(cursor), userId);
        return new Object[] {
            id, timestamp, Base64.encodeToString(batteryUsageSlot.toByteArray(), Base64.DEFAULT)
        };
    }

    private boolean verifyCaller() {
        if (verifyManagedProfile() && !isManagedDevice()) {
            Log.w(TAG, "not managed device");
            return false;
        }
        if (!verifyAllowlist()) {
            Log.w(TAG, "not verify caller");
            return true;
        }
        final List<String> allowlist = getBatteryUsageAllowlist();
        if (allowlist == null || allowlist.isEmpty()) {
            return DEFAULT_ALLOWED_PACKAGE_NAME.equals(getCallingPackageNonFinal());
        }
        return allowlist.contains(getCallingPackageNonFinal());
    }

    private boolean isManagedDevice() {
        return getContext().getSystemService(DevicePolicyManager.class).isDeviceManaged()
                || getContext().getSystemService(UserManager.class).isManagedProfile();
    }

    private static long getLastFullChargeTimestamp(Context context) {
        final Uri uri =
                new Uri.Builder()
                        .scheme("content")
                        .authority(DatabaseUtils.AUTHORITY)
                        .appendPath(DatabaseUtils.LAST_FULL_CHARGE_TIMESTAMP_PATH)
                        .build();
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                final long timestamp = cursor.getLong(0);
                Log.d(TAG, "getLastFullChargeTimestamp() = " + timestamp);
                return timestamp;
            }
        }
        return 0L;
    }
}
