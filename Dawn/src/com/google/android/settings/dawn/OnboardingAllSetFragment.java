/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.settings.SettingsEnums;
import android.view.View;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_FINISH_ACTION;

public class OnboardingAllSetFragment extends OnboardingStatusBaseFragment {
    private static final String KEY_TRANSIT_CARD_INTRO = "onboarding_allset_transit_card_intro";
    private static final String TAG_INTRODUCTION = "introduction";

    @Override
    protected int getPreferenceXmlResId() {
        return R.xml.onboarding_allset;
    }

    @Override
    protected String getTransitCardIntroPreferenceKey() {
        return KEY_TRANSIT_CARD_INTRO;
    }

    @Override
    protected int getTitleResId() {
        return R.string.onboarding_allset_title;
    }

    @Override
    protected int getDoneButtonTextResId() {
        return R.string.onboarding_button_settings;
    }

    @Override
    protected void onDoneBtnClick(View view) {
        showIntroductionFragment(ONBOARDING_FINISH_ACTION.ALL_SET_SETTINGS);
    }

    @Override
    protected ONBOARDING_FINISH_ACTION getMetricEventWallet() {
        return ONBOARDING_FINISH_ACTION.ALL_SET_WALLET;
    }

    private void showIntroductionFragment(ONBOARDING_FINISH_ACTION action) {
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_COMPLETE,
                        action.getValue());
        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.main_content, new OnboardingIntroductionFragment(), TAG_INTRODUCTION)
                .addToBackStack(null)
                .commit();
    }
}
