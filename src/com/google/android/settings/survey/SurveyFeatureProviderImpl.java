/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.survey;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.lifecycle.LifecycleOwner;

import com.android.settings.R;
import com.android.settings.overlay.SurveyFeatureProvider;

import com.google.android.settings.experiments.PhenotypeProxy;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableMap;

import java.util.ArrayList;
import java.util.List;

/** Starts Settings Intelligence's HaTS survey service for the activities its flag lists. */
public class SurveyFeatureProviderImpl implements SurveyFeatureProvider {
    private static final String TAG = "SurveyFeatureProvider";
    private static final String EXTRA_ACTIVITY_NAME = "activityName";
    private static final String EXTRA_PSD = "psd";
    private static final Splitter.MapSplitter FLAG_SPLITTER =
            Splitter.on(";").omitEmptyStrings().trimResults().withKeyValueSeparator(",");

    static final String ACTIVITY_TRIGGER_ID_FLAG = "HatsConfig__activity_trigger_id_map";
    static final String SURVEY_INTENT = "android.settings.hats.START_SERVICE";

    private final ImmutableMap<String, SurveyPsdProviders.Provider> mPsdProviders =
            SurveyPsdProviders.createProvidersMap();
    private final Context mContext;

    public SurveyFeatureProviderImpl(Context context) {
        mContext = context.getApplicationContext();
    }

    @Override
    public void sendActivityIfAvailable(String simpleKey) {
        if (!shouldSendActivity(simpleKey)) {
            return;
        }
        if (!isProcessInForeground()) {
            Log.w(
                    TAG,
                    "Process is not fully turned foreground, skip starting HaTS service for "
                            + simpleKey);
            return;
        }
        Intent intent = createSurveyIntent(simpleKey);
        SurveyPsdProviders.Provider provider = mPsdProviders.get(simpleKey);
        if (provider != null) {
            ArrayList<Bundle> psd = provider.getPsd(mContext);
            if (psd != null && !psd.isEmpty()) {
                intent.putParcelableArrayListExtra(EXTRA_PSD, psd);
            }
        }
        try {
            mContext.startService(intent);
        } catch (Exception e) {
            Log.w(TAG, "Cannot start HaTS service. " + e.getMessage());
        }
    }

    @Override
    public void checkSurveyAvailable(
            LifecycleOwner lifecycleOwner, String simpleKey, Consumer<Boolean> listener) {
        if (!shouldSendActivity(simpleKey)) {
            listener.accept(false);
            return;
        }
        Intent intent = createSurveyIntent(simpleKey);
        SurveyServiceConnection connection =
                new SurveyServiceConnection.Builder(mContext)
                        .setSimpleKey(simpleKey)
                        .setListener(listener)
                        .build();
        if (mContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)) {
            connection.mBound.set(true);
            lifecycleOwner.getLifecycle().addObserver(connection);
        }
    }

    // The r1 interface still declares the survey methods CP2A removed; they do nothing here.
    @Override
    public void downloadSurvey(Activity activity, String surveyId, @Nullable String data) {}

    @Override
    public boolean showSurveyIfAvailable(Activity activity, String surveyId) {
        return false;
    }

    @Override
    public String getSurveyId(Context context, String simpleKey) {
        return null;
    }

    @Override
    public long getSurveyExpirationDate(Context context, String surveyId) {
        return -1;
    }

    @Override
    public BroadcastReceiver createAndRegisterReceiver(Activity activity) {
        return null;
    }

    private Intent createSurveyIntent(String simpleKey) {
        return new Intent(SURVEY_INTENT)
                .setPackage(mContext.getString(R.string.config_settingsintelligence_package_name))
                .putExtra(EXTRA_ACTIVITY_NAME, simpleKey);
    }

    private boolean shouldSendActivity(String simpleKey) {
        String flag =
                PhenotypeProxy.getStringFlagByPackageAndKey(
                        mContext,
                        mContext.getString(R.string.config_settingsintelligence_package_name),
                        ACTIVITY_TRIGGER_ID_FLAG,
                        "");
        if (flag.isEmpty()) {
            return false;
        }
        try {
            return ImmutableMap.copyOf(FLAG_SPLITTER.split(flag)).containsKey(simpleKey);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Failed to parse activity trigger id flag to map", e);
            return false;
        }
    }

    private boolean isProcessInForeground() {
        List<ActivityManager.RunningAppProcessInfo> processes =
                mContext.getSystemService(ActivityManager.class).getRunningAppProcesses();
        return processes != null
                && processes.getFirst().importance
                        <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
    }
}
