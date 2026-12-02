/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.setup.dock;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentSender;
import android.util.Log;

import com.google.android.setupcompat.util.WizardManagerHelper;
import com.google.android.setupdesign.R;
import com.google.android.setupdesign.util.ThemeHelper;
import com.google.android.setupdesign.util.ThemeResolver;

/** Navigation and theming shared by the dock setup pages. */
public abstract class DockWizardHelper {
    private static final String TAG = "DockWizardHelper";
    private static final int REQUEST_CODE_NEXT = 2; // ???

    /** Starts the next dock setup page, which the caller passes in {@link Intent#EXTRA_INTENT}. */
    public static void goToNext(Activity activity, int resultCode, Intent intent) {
        final IntentSender intentSender =
                intent.getParcelableExtra(Intent.EXTRA_INTENT, IntentSender.class);
        if (intentSender == null) {
            Log.e(TAG, "Intent does not contain a valid " + Intent.EXTRA_INTENT);
            activity.finish();
            return;
        }
        final Intent nextIntent = WizardManagerHelper.getNextIntent(intent, resultCode);
        activity.setResult(resultCode);
        try {
            activity.startIntentSenderForResult(
                    intentSender,
                    REQUEST_CODE_NEXT,
                    nextIntent,
                    /* flagsMask= */ 0,
                    /* flagsValues= */ 0,
                    /* extraFlags= */ 0);
        } catch (IntentSender.SendIntentException e) {
            Log.e(TAG, "Could not navigate to the next activity", e);
            activity.finish();
        }
    }

    /** Applies the setup wizard theme to {@code activity}. */
    public static void setTheme(Activity activity) {
        final int defaultTheme =
                ThemeHelper.isSetupWizardDayNightEnabled(activity)
                        ? R.style.SudThemeGlifV4_DayNight
                        : R.style.SudThemeGlifV4_Light;
        activity.setTheme(
                new ThemeResolver.Builder(ThemeResolver.getDefault())
                        .setDefaultTheme(defaultTheme)
                        .setUseDayNight(true)
                        .build()
                        .resolve(activity.getIntent()));
        ThemeHelper.trySetDynamicColor(activity);
    }
}
