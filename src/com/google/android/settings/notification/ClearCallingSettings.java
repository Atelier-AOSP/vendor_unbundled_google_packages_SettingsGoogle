/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.app.settings.SettingsEnums;

import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import com.google.android.settings.R;

@SearchIndexable
public class ClearCallingSettings extends DashboardFragment {
    private static final String TAG = "ClearCallingSettings";

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.clear_calling_settings);

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.CLEAR_CALLING;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.clear_calling_settings;
    }
}
