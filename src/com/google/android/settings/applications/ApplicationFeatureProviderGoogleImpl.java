/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.applications;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.icu.text.MeasureFormat;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.util.Log;

import com.android.settings.applications.ApplicationFeatureProviderImpl;

import com.google.android.settings.R;

import java.util.Locale;
import java.util.Set;

public class ApplicationFeatureProviderGoogleImpl extends ApplicationFeatureProviderImpl {
    private static final String TAG = "ApplicationFeatureProviderGoogleImpl";
    private static final boolean DEBUG = Log.isLoggable(TAG, Log.DEBUG);

    private static final String WELLBEING_API_AUTHORITY = "com.google.android.apps.wellbeing.api";
    private static final String METHOD_GET_APP_USAGE_MILLIS = "get_app_usage_millis";
    private static final String EXTRA_PACKAGE_NAME = "packageName";
    private static final String EXTRA_SUCCESS = "success";
    private static final String EXTRA_DATA = "data";
    private static final String EXTRA_TOTAL_TIME_MILLIS = "total_time_millis";

    private final Context mContext;

    public ApplicationFeatureProviderGoogleImpl(
            Context context, PackageManager pm, IPackageManager pms, DevicePolicyManager dpm) {
        super(context, pm, pms, dpm);
        mContext = context;
    }

    @Override
    public Set<String> getKeepEnabledPackages() {
        final Set<String> keepEnabledPackages = super.getKeepEnabledPackages();
        keepEnabledPackages.add("com.google.android.inputmethod.latin");
        keepEnabledPackages.add("com.google.android.dialer");
        keepEnabledPackages.add("com.google.android.apps.wellbeing");
        keepEnabledPackages.add("com.google.android.settings.intelligence");
        keepEnabledPackages.add("com.google.android.ims");
        keepEnabledPackages.add("com.google.android.euicc");
        return keepEnabledPackages;
    }

    @Override
    public CharSequence getTimeSpentInApp(String packageName) {
        try {
            if (!isPrivilegedApp(WELLBEING_API_AUTHORITY)) {
                if (DEBUG) {
                    Log.d(TAG, "Not a privileged app.");
                }
                return "";
            }
            final Bundle extras = new Bundle();
            extras.putString(EXTRA_PACKAGE_NAME, packageName);
            final Bundle result =
                    mContext.getContentResolver()
                            .call(
                                    WELLBEING_API_AUTHORITY,
                                    METHOD_GET_APP_USAGE_MILLIS,
                                    null /* arg */,
                                    extras);
            if (result == null || !result.getBoolean(EXTRA_SUCCESS)) {
                if (DEBUG) {
                    Log.d(TAG, "Provider call unsuccessful");
                }
                return "";
            }
            final Bundle data = result.getBundle(EXTRA_DATA);
            if (data == null) {
                if (DEBUG) {
                    Log.d(TAG, "data bundle is null.");
                }
                return "";
            }
            return mContext.getString(
                    R.string.screen_time_summary_usage_today,
                    getReadableDuration(
                            data.getLong(EXTRA_TOTAL_TIME_MILLIS),
                            MeasureFormat.FormatWidth.SHORT,
                            R.string.duration_less_than_one_minute,
                            /* useFormatWidthForSingleUnit= */ false));
        } catch (Exception e) {
            Log.w(TAG, "Error getting time spent for app " + packageName, e);
            return "";
        }
    }

    String getReadableDuration(
            Long timeInMillis,
            MeasureFormat.FormatWidth formatWidth,
            int lessThanOneMinuteResId,
            boolean useFormatWidthForSingleUnit) {
        long remainingMillis = timeInMillis;
        long hours = 0;
        long minutes = 0;
        if (remainingMillis >= DateUtils.HOUR_IN_MILLIS) {
            hours = remainingMillis / DateUtils.HOUR_IN_MILLIS;
            remainingMillis -= DateUtils.HOUR_IN_MILLIS * hours;
        }
        if (remainingMillis >= DateUtils.MINUTE_IN_MILLIS) {
            minutes = remainingMillis / DateUtils.MINUTE_IN_MILLIS;
            remainingMillis -= DateUtils.MINUTE_IN_MILLIS * minutes;
        }
        final Locale locale = Locale.getDefault();
        if (hours > 0 && minutes > 0) {
            return MeasureFormat.getInstance(locale, formatWidth)
                    .formatMeasures(
                            new Measure(hours, MeasureUnit.HOUR),
                            new Measure(minutes, MeasureUnit.MINUTE));
        }
        // A single unit is written out in full unless useFormatWidthForSingleUnit is set.
        final MeasureFormat.FormatWidth singleUnitWidth =
                useFormatWidthForSingleUnit ? formatWidth : MeasureFormat.FormatWidth.WIDE;
        if (hours > 0) {
            return MeasureFormat.getInstance(locale, singleUnitWidth)
                    .formatMeasures(new Measure(hours, MeasureUnit.HOUR));
        }
        if (minutes > 0) {
            return MeasureFormat.getInstance(locale, singleUnitWidth)
                    .formatMeasures(new Measure(minutes, MeasureUnit.MINUTE));
        }
        if (remainingMillis > 0) {
            return mContext.getResources().getString(lessThanOneMinuteResId);
        }
        return MeasureFormat.getInstance(locale, singleUnitWidth)
                .formatMeasures(new Measure(0, MeasureUnit.MINUTE));
    }

    boolean isPrivilegedApp(String authority) {
        final ProviderInfo providerInfo =
                mContext.getPackageManager().resolveContentProvider(authority, 0);
        if (providerInfo == null) {
            return false;
        }
        return providerInfo.applicationInfo.isPrivilegedApp();
    }
}
