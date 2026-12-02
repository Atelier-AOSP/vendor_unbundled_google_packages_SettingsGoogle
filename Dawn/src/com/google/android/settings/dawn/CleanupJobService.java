/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.util.Log;

import java.io.IOException;

public class CleanupJobService extends JobService {
    private static final String TAG = "CleanupJobService";

    @Override
    public boolean onStartJob(JobParameters params) {
        Log.d(TAG, "Cleanup job started.");
        new Thread(() -> performCleanup(params)).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        Log.w(TAG, "Cleanup job was cancelled or stopped by the system.");
        return true;
    }

    private void performCleanup(JobParameters params) {
        Context context = getApplicationContext();
        OnboardingStateRepository repository = new OnboardingStateRepository(context);
        AccountManager accountManager = AccountManager.get(context);
        try {
            Account[] accounts =
                    accountManager.getAccountsByType(OnboardingUtils.ACCOUNT_TYPE_GOOGLE);
            if (repository.performFullCleanupBlocking(accounts)) {
                Log.d(TAG, "Cleanup job completed successfully, and the state file was modified.");
            } else {
                Log.d(TAG, "Cleanup job completed successfully, no modifications were necessary.");
            }
            jobFinished(params, false);
        } catch (IOException e) {
            Log.e(TAG, "Failed to perform cleanup job due to an I/O error.", e);
            jobFinished(params, true);
        } catch (Exception e) {
            Log.e(TAG, "An unexpected error occurred during cleanup job.", e);
            jobFinished(params, true);
        }
    }
}
