/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.core.instrumentation;

import android.content.Context;
import android.util.FeatureFlagUtils;
import android.util.Log;
import android.util.Pair;

import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.LogWriter;

/** Logs page visibility and preference changes to logcat when its feature flag is set. */
public class AdbMetricsLogWriter implements LogWriter {
    private static final String TAG = "AdbMetricsLogWriter";
    private static final String FEATURE_FLAG = "settings_adb_metrics_writer";

    private final Context mContext = FeatureFactory.getAppContext();

    @Override
    public void visible(Context context, int source, int category, int latency) {
        if (isEnabled()) {
            Log.v(
                    TAG,
                    "visible (pageId = "
                            + category
                            + ", source = "
                            + source
                            + " , latency = "
                            + latency
                            + ")");
        }
    }

    @Override
    public void hidden(Context context, int category, int visibleTime) {
        if (isEnabled()) {
            Log.v(TAG, "hidden (pageId = " + category + ", visibleTime = " + visibleTime + ")");
        }
    }

    @Override
    public void clicked(int category, String key) {
        if (isEnabled()) {
            Log.v(TAG, "clicked (pageId = " + category + ", key = " + key + ")");
        }
    }

    @Override
    public void changed(int category, String key, int value) {
        if (isEnabled()) {
            Log.v(
                    TAG,
                    "changed (pageId = "
                            + category
                            + ", key = "
                            + key
                            + ", value = "
                            + value
                            + ")");
        }
    }

    // Stock checks the flag in the action() variants but logs nothing.

    @Override
    public void action(Context context, int category, Pair<Integer, Object>... taggedData) {
        isEnabled();
    }

    @Override
    public void action(Context context, int category, int value) {
        isEnabled();
    }

    @Override
    public void action(Context context, int category, boolean value) {
        isEnabled();
    }

    @Override
    public void action(Context context, int category, String pkg) {
        isEnabled();
    }

    @Override
    public void action(int attribution, int action, int pageId, String key, int value) {
        isEnabled();
    }

    private boolean isEnabled() {
        return FeatureFlagUtils.isEnabled(mContext, FEATURE_FLAG);
    }
}
