/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.bugreport;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.android.settings.fuelgauge.BatteryBackupHelper;
import com.android.settings.fuelgauge.BatteryOptimizationActionLogUtils;
import com.android.settings.fuelgauge.BatteryOptimizeLogUtils;

import java.io.FileDescriptor;
import java.io.PrintWriter;

/** Adds the battery optimization history to bug reports through dumpsys. */
public class DumpDataContentProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public void dump(FileDescriptor fd, PrintWriter writer, String[] args) {
        Context context = getContext().getApplicationContext();
        if (context == null) {
            writer.println("Failed to dump optimize state: null context.");
            return;
        }
        BatteryOptimizeLogUtils.printBatteryOptimizeHistoricalLog(context, writer);
        writer.flush();
        BatteryOptimizationActionLogUtils.printBatteryOptimizationActionLogs(context, writer);
        writer.flush();
        BatteryBackupHelper.dumpHistoricalData(context, writer);
        writer.flush();
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        throw new UnsupportedOperationException("Unsupported!");
    }

    @Override
    public String getType(Uri uri) {
        throw new UnsupportedOperationException("Unsupported!");
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Unsupported!");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Unsupported!");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Unsupported!");
    }
}
