/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.warranty;

import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.SettingsPreferenceFragment;

import com.google.android.settings.R;

import java.util.List;

/** Lists the countries of purchase whose warranty can be shown. */
public class WarrantyFragment extends SettingsPreferenceFragment {
    private static final String TAG = "WarrantyFragment";
    static final String ACTION_WARRANTY_DETAILS = "android.settings.WARRANTY_DETAILS";
    static final String EXTRA_GPN = "gpn";

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.LIMITED_WARRANTY_COUNTRY_LIST;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final List<WarrantyInfo> warrantyInfos =
                new WarrantyManager(requireContext()).getWarrantyInfos();
        if (warrantyInfos.isEmpty()) {
            Log.e(TAG, "There is no warranties, close activity.");
            finish();
        }
        addPreferencesFromResource(R.xml.warranty_list);
        for (WarrantyInfo warrantyInfo : warrantyInfos) {
            getPreferenceScreen().addPreference(createPreference(warrantyInfo));
        }
    }

    private Preference createPreference(WarrantyInfo warrantyInfo) {
        final Preference preference = new Preference(requireContext());
        preference.setTitle(warrantyInfo.getDisplayName());
        preference.setOnPreferenceClickListener(pref -> {
            final Intent intent = new Intent(ACTION_WARRANTY_DETAILS);
            intent.setPackage(getContext().getPackageName());
            intent.putExtra(EXTRA_GPN, warrantyInfo.getGpn());
            startActivity(intent);
            return true;
        });
        return preference;
    }
}
