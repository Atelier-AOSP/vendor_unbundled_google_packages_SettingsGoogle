/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty;

import android.content.Intent;

import com.android.settings.SettingsActivity;

/** Shows the warranties of this device. */
public class WarrantyActivity extends SettingsActivity {

    @Override
    public Intent getIntent() {
        final Intent intent = new Intent(super.getIntent());
        intent.putExtra(EXTRA_SHOW_FRAGMENT, WarrantyFragment.class.getName());
        return intent;
    }

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return WarrantyFragment.class.getName().equals(fragmentName);
    }
}
