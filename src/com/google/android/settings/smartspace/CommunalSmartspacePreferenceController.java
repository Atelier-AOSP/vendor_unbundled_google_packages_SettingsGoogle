/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.smartspace;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

/** Opens the launcher's At a Glance settings from the communal settings page. */
public class CommunalSmartspacePreferenceController extends BasePreferenceController {
    private static final String EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key";
    private static final String HOME_SETTINGS_PACKAGE = "com.google.android.apps.nexuslauncher";
    private static final String SMARTSPACE_PREFERENCE_KEY = "pref_smartspace";

    public CommunalSmartspacePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            return false;
        }
        mContext.startActivity(getOpenSmartspaceSettingsIntent());
        return true;
    }

    private static Intent getOpenSmartspaceSettingsIntent() {
        return new Intent(Intent.ACTION_APPLICATION_PREFERENCES)
                .setPackage(HOME_SETTINGS_PACKAGE)
                .putExtra(EXTRA_FRAGMENT_ARG_KEY, SMARTSPACE_PREFERENCE_KEY);
    }
}
