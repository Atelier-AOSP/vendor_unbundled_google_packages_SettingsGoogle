/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.internal.os.PowerProfile;
import com.android.settings.fuelgauge.batteryusage.BatteryChartPreferenceController;
import com.android.settings.fuelgauge.batteryusage.BatteryDiffEntry;
import com.android.settings.fuelgauge.batteryusage.bugreport.LogUtils;
import com.android.settingslib.fuelgauge.BatteryUtils;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.List;

/** Serves the per-app battery usage since the last full charge. */
public final class BatteryUsageContentProvider extends ContentProvider {
    private static final String TAG = "BatteryUsageContentProvider";
    private static final String AUTHORITY = "com.google.android.settings.fuelgauge.provider";
    private static final String BATTERY_USAGE_STATE_PATH = "BatteryUsageState";
    private static final int BATTERY_USAGE_STATE_CODE = 1;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        URI_MATCHER.addURI(AUTHORITY, BATTERY_USAGE_STATE_PATH, BATTERY_USAGE_STATE_CODE);
    }

    @VisibleForTesting static List<BatteryDiffEntry> sCacheBatteryDiffEntries = null;

    @Override
    public boolean onCreate() {
        Log.v(TAG, "initialize provider");
        return true;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        Log.d(TAG, "query:" + uri);
        if (URI_MATCHER.match(uri) != BATTERY_USAGE_STATE_CODE) {
            return null;
        }
        return getBatteryUsageData();
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("insert() unsupported!");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("update() unsupported!");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("delete() unsupported!");
    }

    @Override
    public void dump(FileDescriptor fd, PrintWriter writer, String[] args) {
        Context context = getContext();
        if (context == null) {
            Log.w(TAG, "failed to dump BatteryUsage state: null context");
            return;
        }
        Context appContext = context.getApplicationContext();
        if (appContext == null) {
            Log.w(TAG, "failed to dump BatteryUsage state: null application context");
            return;
        }
        if (BatteryUtils.isAdditionalProfile(appContext)) {
            Log.w(TAG, "ignore battery usage states dump in the additional profile");
            return;
        }
        writer.println("dump BatteryUsage states:");
        writer.println(
                "\tPowerProfile.getAveragePowerForOrdinal(): "
                        + new PowerProfile(appContext)
                                .getAveragePowerForOrdinal(
                                        PowerProfile.POWER_GROUP_DISPLAY_SCREEN_FULL, 0));
        LogUtils.dumpBatteryReattributeDatabaseHist(appContext, writer);
        LogUtils.dumpBatteryUsageStats(appContext, writer);
    }

    private Cursor getBatteryUsageData() {
        List<BatteryDiffEntry> batteryDiffEntries = sCacheBatteryDiffEntries;
        if (batteryDiffEntries == null) {
            batteryDiffEntries =
                    BatteryChartPreferenceController.getAppBatteryUsageData(getContext());
        }
        if (batteryDiffEntries == null || batteryDiffEntries.isEmpty()) {
            Log.w(TAG, "no data found in the getBatterySinceLastFullChargeUsageData()");
            return null;
        }
        final MatrixCursor cursor = new MatrixCursor(BatteryUsageContract.KEYS_BATTERY_USAGE_STATE);
        batteryDiffEntries.forEach(entry -> {
            if (!entry.isSystemEntry() && entry.getPercentage() != 0) {
                addUsageDataRow(cursor, entry);
            }
        });
        Log.d(TAG, "usage data count:" + cursor.getCount());
        return cursor;
    }

    private static void addUsageDataRow(MatrixCursor cursor, BatteryDiffEntry entry) {
        final String packageName = entry.getPackageName();
        if (packageName == null) {
            Log.w(TAG, "no package name found for\n" + entry);
            return;
        }
        cursor.addRow(
                new Object[] {
                    entry.mUserId,
                    packageName,
                    entry.getPercentage(),
                    entry.mForegroundUsageTimeInMs,
                    entry.mBackgroundUsageTimeInMs
                });
    }
}
