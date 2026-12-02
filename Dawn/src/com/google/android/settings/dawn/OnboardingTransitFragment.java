/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.HelpUtils;
import com.android.settingslib.widget.SegmentedButtonPreference;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.settings.dawn.MetricEventProperties.SWITCH_STATE;

public class OnboardingTransitFragment extends CollapsingToolbarFooterBaseFragment {
    private static final String TAG = "OnboardingTransitFragment";
    private static final String KEY_INTRODUCTION = "onboarding_transit_mode_introduction";
    private static final String KEY_SEGMENT_BUTTON = "onboarding_segment_button";
    private static final String KEY_BLUETOOTH_SWITCH = "onboarding_bluetooth_switch";
    private static final String TAG_FINISH = "finish";
    private static final int SOUND_INDEX_ON = 0;
    private static final int SOUND_INDEX_VIBRATE = 1;
    private static final int SOUND_INDEX_SILENT = 2;
    private static final int SOUND_INDEX_UNSET = -1;

    SwitchPreferenceCompat mBluetoothPreference;
    private DataStoreViewModel mDataStoreViewModel;
    SegmentedButtonPreference mSegmentButtons;
    int mInitialSoundIndex = SOUND_INDEX_UNSET;
    boolean mInitialBTStatus = false;
    private boolean mInitialBTStatusSet = false;
    private boolean mIsTransitSettingsLaunched = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        mDataStoreViewModel =
                new ViewModelProvider(requireActivity()).get(DataStoreViewModel.class);
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.d(TAG, "onCreatePreferences");
        addPreferencesFromResource(R.xml.onboarding_transit);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");
        FragmentActivity activity = requireActivity();
        if (activity != null) {
            activity.setTitle(R.string.onboarding_setup_transit_mode);
        }
        getFooterButton().setText(R.string.onboarding_button_next);
        getFooterButton().setOnClickListener(this::onNextBtnClick);
        CustomizedFooterPreference introduction = findPreference(KEY_INTRODUCTION);
        if (introduction != null) {
            introduction.setMainTitle(
                    requireContext().getString(R.string.onboarding_transit_mode_main_footer_title));
            introduction.setLearnMoreText(
                    requireContext().getString(R.string.onboarding_transit_mode_introduction_link));
            introduction.setLearnMoreAction(v -> openLearnMorePage());
        }
        setupRingerModePreference();
        setupBluetoothPreference();
        initViewModelObservers();
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_TRANSIT_PAGE_VIEW);
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        addMenu();
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        removeMenu();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "onDestroyView");
        if (mSegmentButtons != null) {
            int soundIndex = mSegmentButtons.getCheckedIndex();
            Log.d(
                    TAG,
                    "onDestroyView, curSoundIndex: "
                            + soundIndex
                            + ", initSoundIndex: "
                            + mInitialSoundIndex);
            if (soundIndex != mInitialSoundIndex) {
                getMetricsFeatureProvider()
                        .action(
                                requireContext(),
                                SettingsEnums
                                        .ACTION_TRANSIT_ONBOARDING_TRANSIT_SOUND_CHANGED_ON_EXIT,
                                soundIndex);
            }
            getMetricsFeatureProvider()
                    .action(
                            requireContext(),
                            SettingsEnums.ACTION_TRANSIT_ONBOARDING_TRANSIT_SOUND_EXIT,
                            soundIndex);
        }
        if (mBluetoothPreference != null) {
            boolean isChecked = mBluetoothPreference.isChecked();
            Log.d(
                    TAG,
                    "onDestroyView, curBTStatus: "
                            + isChecked
                            + ", initBTStatus: "
                            + mInitialBTStatus);
            int state = isChecked ? SWITCH_STATE.ON.getValue() : SWITCH_STATE.OFF.getValue();
            if (isChecked != mInitialBTStatus) {
                getMetricsFeatureProvider()
                        .action(
                                requireContext(),
                                SettingsEnums
                                        .ACTION_TRANSIT_ONBOARDING_TRANSIT_BLUETOOTH_CHANGED_ON_EXIT,
                                state);
            }
            getMetricsFeatureProvider()
                    .action(
                            requireContext(),
                            SettingsEnums.ACTION_TRANSIT_ONBOARDING_TRANSIT_BLUETOOTH_EXIT,
                            state);
        }
    }

    void onNextBtnClick(View view) {
        Log.d(TAG, "onNextBtnClick");
        if (!mIsTransitSettingsLaunched) {
            mDataStoreViewModel.setStringValue(
                    DataStoreViewModel.KEY_TRANSIT_SETTINGS_LAUNCHED, "true");
            Log.d(TAG, "Setting TRANSIT_SETTINGS_LAUNCHED_KEY");
        }
        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.main_content, new OnboardingFinishFragment(), TAG_FINISH)
                .addToBackStack(null)
                .commit();
    }

    void handleButtonClick(MaterialButtonToggleGroup group, int checkedId, boolean isChecked) {
        Log.d(TAG, "handleButtonClick, isChecked: " + isChecked);
        if (mSegmentButtons != null) {
            int index = mSegmentButtons.getCheckedIndex();
            Log.d(TAG, "handleButtonClick, index: " + index);
            mDataStoreViewModel.setStringValue(
                    DataStoreViewModel.KEY_RINGER_MODE_INDEX, Integer.toString(index));
        }
    }

    private void setupRingerModePreference() {
        mSegmentButtons = findPreference(KEY_SEGMENT_BUTTON);
        if (mSegmentButtons == null) {
            return;
        }
        setupSegmentButton(
                SOUND_INDEX_ON,
                getString(R.string.onboarding_transit_mode_sound_on),
                R.drawable.dawn_ic_notifications_on);
        setupSegmentButton(
                SOUND_INDEX_VIBRATE,
                getString(R.string.onboarding_transit_mode_vibrate_only),
                R.drawable.dawn_ic_vibration);
        setupSegmentButton(
                SOUND_INDEX_SILENT,
                getString(R.string.onboarding_transit_mode_silent),
                R.drawable.dawn_ic_notifications_off);
        mSegmentButtons.setOnButtonClickListener(this::handleButtonClick);
    }

    private void setupSegmentButton(int index, String text, int iconResId) {
        mSegmentButtons.setUpButton(index, text, iconResId);
        mSegmentButtons.setButtonEnabled(index, true);
        mSegmentButtons.setButtonVisibility(index, true);
    }

    private void setupBluetoothPreference() {
        mBluetoothPreference = findPreference(KEY_BLUETOOTH_SWITCH);
        if (mBluetoothPreference == null) {
            return;
        }
        mBluetoothPreference.setOnPreferenceChangeListener((preference, newValue) -> {
            boolean isChecked = (Boolean) newValue;
            Log.d(TAG, "setupBluetoothPreference, isChecked: " + isChecked);
            mDataStoreViewModel.setStringValue(
                    DataStoreViewModel.KEY_BLUETOOTH, Boolean.toString(isChecked));
            return true;
        });
    }

    private void initViewModelObservers() {
        mDataStoreViewModel
                .getRingerModeIndex()
                .observe(
                        getViewLifecycleOwner(),
                        ringerMode -> {
                            Log.d(TAG, "Observer: ringerMode value received: " + ringerMode);
                            if (mSegmentButtons != null) {
                                int index =
                                        TextUtils.isEmpty(ringerMode)
                                                ? SOUND_INDEX_VIBRATE
                                                : Integer.parseInt(ringerMode);
                                mSegmentButtons.setCheckedIndex(index);
                                if (mInitialSoundIndex == SOUND_INDEX_UNSET) {
                                    mInitialSoundIndex = index;
                                }
                            }
                        });
        mDataStoreViewModel
                .getBluetoothStatus()
                .observe(
                        getViewLifecycleOwner(),
                        btStatus -> {
                            Log.d(TAG, "Observer: btStatus value received: " + btStatus);
                            if (mBluetoothPreference != null) {
                                boolean enabled =
                                        btStatus == null || Boolean.parseBoolean(btStatus);
                                mBluetoothPreference.setChecked(enabled);
                                if (!mInitialBTStatusSet) {
                                    mInitialBTStatus = enabled;
                                    mInitialBTStatusSet = true;
                                }
                            }
                        });
        mDataStoreViewModel
                .getTransitSettingsLaunched()
                .observe(
                        getViewLifecycleOwner(),
                        launched -> {
                            Log.d(TAG, "transit settings launched: " + launched);
                            mIsTransitSettingsLaunched = launched != null;
                        });
    }

    private void openLearnMorePage() {
        Intent intent = new Intent();
        intent.setAction(Intent.ACTION_VIEW);
        intent.setData(
                HelpUtils.uriWithAddedParameters(
                        requireContext(), Uri.parse(getString(R.string.learn_more_url_modes))));
        startActivity(intent);
    }
}
