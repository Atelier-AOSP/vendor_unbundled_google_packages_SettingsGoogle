/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.app.settings.SettingsEnums;
import android.content.Context;

import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import com.google.android.settings.R;

@SearchIndexable
public class AdaptiveVibrationSettings extends DashboardFragment {
    private static final String TAG = "AdaptiveVibrationSettings";

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.adaptive_vibration_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return AdaptiveVibrationSettings.isPageSearchEnabled(context);
                }
            };

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.ADAPTIVE_VIBRATION;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.adaptive_vibration_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public String getPreferenceScreenBindingKey(Context context) {
        return AdaptiveVibrationScreen.KEY;
    }

    static boolean isPageSearchEnabled(Context context) {
        return context.getResources().getBoolean(R.bool.config_adaptive_alert_vibration_enabled);
    }
}
