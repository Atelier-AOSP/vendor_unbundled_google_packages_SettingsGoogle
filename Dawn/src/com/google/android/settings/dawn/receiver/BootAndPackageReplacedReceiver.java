/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.google.android.settings.dawn.JobSchedulerHelper;

public class BootAndPackageReplacedReceiver extends BroadcastReceiver {
    private static final String TAG = "BootAndPackageReplacedReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(intent.getAction())
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            JobSchedulerHelper.scheduleCleanupJob(context);
            return;
        }
        Log.d(TAG, "Unexpected action: " + intent.getAction());
    }
}
