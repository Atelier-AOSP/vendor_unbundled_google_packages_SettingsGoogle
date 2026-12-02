/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge;

import android.content.Intent;

import com.android.settings.SettingsActivity;
import com.android.settings.fuelgauge.batteryusage.PowerUsageAdvanced;

/** Opens the battery usage page for Settings Intelligence. */
public final class PowerUsageAdvancedActivity extends SettingsActivity {

    @Override
    public Intent getIntent() {
        final Intent intent = new Intent(super.getIntent());
        intent.putExtra(EXTRA_SHOW_FRAGMENT, PowerUsageAdvanced.class.getName());
        return intent;
    }

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return PowerUsageAdvanced.class.getName().equals(fragmentName);
    }
}
