/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.touch;

import com.android.settings.SettingsActivity;

public class TouchSensitivitySettingsActivity extends SettingsActivity {

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return TouchSensitivitySettings.class.getName().equals(fragmentName);
    }
}
