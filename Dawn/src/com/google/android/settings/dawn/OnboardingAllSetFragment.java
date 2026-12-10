/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.preference.Preference;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_FINISH_ACTION;

public class OnboardingAllSetFragment extends OnboardingStatusBaseFragment {
    private static final String KEY_INTRO = "onboarding_allset_intro";
    private static final String KEY_TRANSIT_CARD_INTRO = "onboarding_allset_transit_card_intro";
    private static final String TAG_INTRODUCTION = "introduction";
    private static final float FOOTER_BUTTON_SPACING_DP = 8f;

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (!OnboardingUtils.isUiRefreshV2Enabled(requireContext())) {
            return;
        }
        mTransitCardViewModel.getIsTransitCardAllowed().removeObservers(getViewLifecycleOwner());
        Preference intro = findPreference(KEY_INTRO);
        if (intro != null) {
            intro.setTitle(R.string.onboarding_allset_introduction_detailed);
        }
        Button doneButton = getFooterButton();
        Button adjustSettingsButton = getFooterButtonDynamic();
        doneButton.setText(R.string.onboarding_button_done);
        doneButton.setOnClickListener(v -> finishOnboarding(ONBOARDING_FINISH_ACTION.DONE));
        adjustSettingsButton.setText(R.string.onboarding_button_adjust_settings);
        adjustSettingsButton.setVisibility(View.VISIBLE);
        adjustSettingsButton.setOnClickListener(
                v -> showIntroductionFragment(ONBOARDING_FINISH_ACTION.ALL_SET_SETTINGS));
        // Put "Done" above "Adjust settings", both full width.
        LinearLayout buttonContainer = (LinearLayout) doneButton.getParent();
        if (buttonContainer == null) {
            return;
        }
        buttonContainer.setOrientation(LinearLayout.VERTICAL);
        buttonContainer.removeView(doneButton);
        buttonContainer.removeView(adjustSettingsButton);
        buttonContainer.addView(doneButton);
        buttonContainer.addView(adjustSettingsButton);
        ViewGroup.LayoutParams doneParams = doneButton.getLayoutParams();
        doneParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
        doneButton.setLayoutParams(doneParams);
        ViewGroup.LayoutParams adjustSettingsParams = adjustSettingsButton.getLayoutParams();
        adjustSettingsParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
        adjustSettingsButton.setLayoutParams(adjustSettingsParams);
        int spacing =
                (int)
                        TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP,
                                FOOTER_BUTTON_SPACING_DP,
                                getResources().getDisplayMetrics());
        ViewGroup.MarginLayoutParams doneMargins =
                (ViewGroup.MarginLayoutParams) doneButton.getLayoutParams();
        doneMargins.bottomMargin = spacing;
        doneButton.setLayoutParams(doneMargins);
    }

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
