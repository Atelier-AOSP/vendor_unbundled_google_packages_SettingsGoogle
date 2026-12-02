/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.android.settingslib.widget.TopIntroPreference;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_FINISH_ACTION;

public abstract class OnboardingStatusBaseFragment extends CollapsingToolbarFooterBaseFragment {
    private static final String TAG = "OnboardingStatusBase";

    protected EntrySourceViewModel mEntrySourceViewModel;
    protected OnboardingSettingsActivity mOnboardingActivity;
    protected OnboardingEventInterface mOnboardingEvent;
    protected TopIntroPreference mTransitCardIntro;
    protected TransitCardViewModel mTransitCardViewModel;

    protected abstract int getDoneButtonTextResId();

    protected abstract ONBOARDING_FINISH_ACTION getMetricEventWallet();

    protected abstract int getPreferenceXmlResId();

    protected abstract int getTitleResId();

    protected abstract String getTransitCardIntroPreferenceKey();

    protected abstract void onDoneBtnClick(View view);

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        mOnboardingEvent = (OnboardingEventInterface) context;
        if (context instanceof OnboardingSettingsActivity) {
            mOnboardingActivity = (OnboardingSettingsActivity) context;
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.d(TAG, "onCreatePreferences");
        addPreferencesFromResource(getPreferenceXmlResId());
        mTransitCardIntro = findPreference(getTransitCardIntroPreferenceKey());
        if (mTransitCardIntro != null) {
            mTransitCardIntro.setVisible(false);
        }
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FragmentActivity activity = requireActivity();
        if (activity != null) {
            activity.setTitle(getTitleResId());
        }
        getFooterButton().setText(getDoneButtonTextResId());
        getFooterButton().setOnClickListener(this::onDoneBtnClick);
        getFooterButtonDynamic().setVisibility(View.GONE);
        getFooterButtonDynamic().setText(R.string.onboarding_button_to_google_wallet);
        getFooterButtonDynamic().setOnClickListener(this::onWalletEntryClick);
        mEntrySourceViewModel =
                new ViewModelProvider(requireActivity()).get(EntrySourceViewModel.class);
        mTransitCardViewModel =
                new ViewModelProvider(requireActivity()).get(TransitCardViewModel.class);
        if (mOnboardingActivity != null && mOnboardingActivity.isLaunchedFromWallet()) {
            if (mTransitCardIntro != null) {
                mTransitCardIntro.setVisible(false);
            }
            getFooterButtonDynamic().setVisibility(View.GONE);
            Log.d(TAG, "Launched from Wallet, hiding transit card UI.");
            return;
        }
        mTransitCardViewModel
                .getIsTransitCardAllowed()
                .observe(
                        getViewLifecycleOwner(),
                        isAllowed -> {
                            Log.d(TAG, "Observer received isTransitCardAllowed: " + isAllowed);
                            if (isAllowed != null && isAllowed) {
                                if (mTransitCardIntro != null) {
                                    mTransitCardIntro.setVisible(true);
                                }
                                getFooterButtonDynamic().setVisibility(View.VISIBLE);
                            } else {
                                if (mTransitCardIntro != null) {
                                    mTransitCardIntro.setVisible(false);
                                }
                                getFooterButtonDynamic().setVisibility(View.GONE);
                            }
                        });
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        if (shouldShowActionMenu()) {
            addMenu();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        if (shouldShowActionMenu()) {
            removeMenu();
        }
    }

    protected void onWalletEntryClick(View view) {
        Log.d(TAG, "onWalletEntryClick");
        Intent walletIntent = OnboardingUtils.createWalletIntent(requireContext());
        if (requireContext().getPackageManager().resolveActivity(walletIntent, 0) != null) {
            requireContext().startActivity(walletIntent);
        } else {
            Log.w(TAG, "startWalletActivity, can't start Wallet activity");
        }
        finishOnboarding(getMetricEventWallet());
    }

    protected void finishOnboarding(ONBOARDING_FINISH_ACTION action) {
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_COMPLETE,
                        action.getValue());
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_COMPLETE_ENTRY_SOURCE,
                        mEntrySourceViewModel.getEntrySourceValue());
        Log.d(TAG, "finishOnboarding");
        mOnboardingEvent.finishOnboarding();
    }

    private boolean shouldShowActionMenu() {
        return getPreferenceXmlResId() == R.xml.onboarding_finish;
    }
}
