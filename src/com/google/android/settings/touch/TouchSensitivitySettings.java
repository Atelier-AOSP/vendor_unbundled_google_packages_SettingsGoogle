/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch;

import android.app.settings.SettingsEnums;
import android.content.Context;

import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import com.google.android.settings.R;

@SearchIndexable
public class TouchSensitivitySettings extends DashboardFragment {
    private static final String TAG = "TouchSensitivitySettings";

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.touch_sensitivity_settings);

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.TOUCH_SENSITIVITY_SETTINGS;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.touch_sensitivity_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public String getPreferenceScreenBindingKey(Context context) {
        return TouchSensitivityScreen.KEY;
    }
}
