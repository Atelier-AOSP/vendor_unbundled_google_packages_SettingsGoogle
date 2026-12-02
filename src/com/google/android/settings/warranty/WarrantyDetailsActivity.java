/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty;

import android.content.Intent;

import com.android.settings.SettingsActivity;

/** Shows the text of one warranty. */
public class WarrantyDetailsActivity extends SettingsActivity {

    @Override
    public Intent getIntent() {
        final Intent intent = new Intent(super.getIntent());
        intent.putExtra(EXTRA_SHOW_FRAGMENT, WarrantyDetailsFragment.class.getName());
        return intent;
    }

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return WarrantyDetailsFragment.class.getName().equals(fragmentName);
    }
}
