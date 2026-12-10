/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.os.Bundle;
import android.view.View;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.ButtonPreference;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import com.google.android.settings.R;

import java.util.List;

/** The expressive VPN app bypass screen, hosted by {@link AppBypassActivity}. */
public class AppBypassFragment extends SettingsBasePreferenceFragment {
    private static final String KEY_CARRIER_APP_BYPASS_TOGGLE = "carrier_app_bypass_toggle";
    private static final String KEY_CARRIER_APPS_SUGGESTION_CHIP = "carrier_apps_suggestion_chip";
    private static final String KEY_ENABLED_APPS_CATEGORY = "enabled_apps_category";
    private static final String KEY_CANDIDATE_APPS_CATEGORY = "candidate_apps_category";
    private static final String KEY_ENABLED_APPS_HINT = "enabled_apps_hint";

    private AppBypassActivity mActivity;
    private SwitchPreferenceCompat mCarrierAppBypassSwitch;
    private ButtonPreference mCarrierAppsSuggestionChip;
    private PreferenceCategory mEnabledAppsCategory;
    private PreferenceCategory mCandidateAppsCategory;
    private Preference mEnabledAppsHint;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.vpn_app_bypass_preferences);
        mActivity = (AppBypassActivity) getActivity();
        mCarrierAppBypassSwitch = findPreference(KEY_CARRIER_APP_BYPASS_TOGGLE);
        mCarrierAppsSuggestionChip = findPreference(KEY_CARRIER_APPS_SUGGESTION_CHIP);
        mEnabledAppsCategory = findPreference(KEY_ENABLED_APPS_CATEGORY);
        mCandidateAppsCategory = findPreference(KEY_CANDIDATE_APPS_CATEGORY);
        mEnabledAppsHint = findPreference(KEY_ENABLED_APPS_HINT);
        initCarrierAppView();
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mActivity
                .mViewModel
                .getAppBypassCandidateLiveData()
                .observe(getViewLifecycleOwner(), this::updateAppCandidateList);
        mActivity
                .mViewModel
                .getAppBypassEnabledLiveData()
                .observe(getViewLifecycleOwner(), this::updateAppEnabledList);
    }

    private void initCarrierAppView() {
        mCarrierAppBypassSwitch.setChecked(
                AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(mActivity));
        mCarrierAppBypassSwitch.setOnPreferenceChangeListener((preference, newValue) -> {
            boolean isChecked = (Boolean) newValue;
            mActivity.handleCarrierAppToggleFromFragment(isChecked);
            // Turning it on waits for the carrier apps bottom sheet result.
            return !isChecked;
        });
        mCarrierAppsSuggestionChip.setVisible(
                !AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(mActivity).isEmpty());
        mCarrierAppsSuggestionChip.setOnClickListener(
                v -> mActivity.launchCarrierAppBypassBottomSheetFromFragment(false));
    }

    /** Updates the carrier app switch and suggestion chip from the shared preferences. */
    public void updateCarrierAppView() {
        if (mCarrierAppBypassSwitch != null) {
            mCarrierAppBypassSwitch.setChecked(
                    AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(mActivity));
        }
        if (mCarrierAppsSuggestionChip != null) {
            mCarrierAppsSuggestionChip.setVisible(
                    !AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(mActivity)
                            .isEmpty());
        }
    }

    private void updateAppEnabledList(List<String> enabledList) {
        mEnabledAppsCategory.removeAll();
        if (enabledList.isEmpty()) {
            mEnabledAppsCategory.addPreference(mEnabledAppsHint);
            return;
        }
        for (String packageName : enabledList) {
            mEnabledAppsCategory.addPreference(
                    new AppBypassPreference(mActivity, packageName, false, mActivity));
        }
    }

    private void updateAppCandidateList(List<String> candidateList) {
        mCandidateAppsCategory.removeAll();
        for (String packageName : candidateList) {
            mCandidateAppsCategory.addPreference(
                    new AppBypassPreference(mActivity, packageName, true, mActivity));
        }
    }
}
