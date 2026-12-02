/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.view.View;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_FINISH_ACTION;

public class OnboardingFinishFragment extends OnboardingStatusBaseFragment {
    private static final String KEY_TRANSIT_CARD_INTRO = "onboarding_finish_transit_card_intro";

    @Override
    protected int getPreferenceXmlResId() {
        return R.xml.onboarding_finish;
    }

    @Override
    protected String getTransitCardIntroPreferenceKey() {
        return KEY_TRANSIT_CARD_INTRO;
    }

    @Override
    protected int getTitleResId() {
        return R.string.onboarding_finish_title;
    }

    @Override
    protected int getDoneButtonTextResId() {
        return R.string.onboarding_button_done;
    }

    @Override
    protected void onDoneBtnClick(View view) {
        finishOnboarding(ONBOARDING_FINISH_ACTION.DONE);
    }

    @Override
    protected ONBOARDING_FINISH_ACTION getMetricEventWallet() {
        return ONBOARDING_FINISH_ACTION.WALLET;
    }
}
