/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.core.instrumentation;

import com.android.settings.core.instrumentation.SettingsMetricsFeatureProvider;

public class SettingsGoogleMetricsFeatureProvider extends SettingsMetricsFeatureProvider {

    @Override
    protected void installLogWriters() {
        super.installLogWriters();
        mLoggerWriters.add(new SearchResultTraceLogWriter());
        mLoggerWriters.add(new AdbMetricsLogWriter());
    }
}
