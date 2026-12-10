/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.Preference;

import com.android.settingslib.widget.BulletPreference;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_SOURCE_TYPE;

public class OnboardingIntroductionFragment extends CollapsingToolbarFooterBaseFragment {
    private static final String TAG = "OnboardingIntroductionFragment";
    private static final String KEY_PREVIEW = "onboarding_introduction_preview";
    private static final String KEY_COMMUTE = "commute_preference_key";
    private static final String KEY_LOCATION = "location_preference_key";
    private static final String KEY_PERMISSION = "permission_preference_key";
    private static final String KEY_TRANSIT = "transit_preference_key";
    private static final String TAG_ADDRESS = "address";

    private AccountInfoViewModel mAccountInfoViewModel;
    private DataStoreViewModel mDataStoreViewModel;
    private EntrySourceViewModel mEntrySourceViewModel;
    private LocationHistoryViewModel mLocationHistoryViewModel;
    private UserAddressesViewModel mUserAddressesViewModel;
    private Boolean mPermissionsEnabled = null;
    private Boolean mIsTransitLaunched = null;
    private boolean mIsNetworkAvailable = true;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableStatusNetworkLogic();
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.d(TAG, "onCreatePreferences");
        addPreferencesFromResource(R.xml.onboarding_introduction);
        setPreviewVisible(false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");
        if (mIsNetworkAvailable) {
            Log.d(TAG, "onViewCreated: showing progress (network available)");
            setProgressVisible(true);
            setFooterVisible(false);
            setPreviewVisible(false);
        } else {
            Log.d(TAG, "onViewCreated: skipping progress show (network unavailable)");
        }
        mUserAddressesViewModel =
                new ViewModelProvider(requireActivity()).get(UserAddressesViewModel.class);
        mLocationHistoryViewModel =
                new ViewModelProvider(requireActivity()).get(LocationHistoryViewModel.class);
        mAccountInfoViewModel =
                new ViewModelProvider(requireActivity()).get(AccountInfoViewModel.class);
        mDataStoreViewModel =
                new ViewModelProvider(requireActivity()).get(DataStoreViewModel.class);
        mEntrySourceViewModel =
                new ViewModelProvider(requireActivity()).get(EntrySourceViewModel.class);
        mLocationHistoryViewModel
                .getIsInitialPermissionsEnabled()
                .observe(
                        getViewLifecycleOwner(),
                        enabled -> {
                            Log.d(
                                    TAG,
                                    "Observer: isInitialPermissionsEnabled value received: "
                                            + enabled);
                            mPermissionsEnabled = enabled;
                            tryUpdateBulletPreferences();
                        });
        mDataStoreViewModel
                .getTransitSettingsLaunched()
                .observe(
                        getViewLifecycleOwner(),
                        launched -> {
                            Log.d(
                                    TAG,
                                    "Observer: transit settings launched value received: "
                                            + launched);
                            mIsTransitLaunched = launched != null;
                            if (mIsTransitLaunched) {
                                getMetricsFeatureProvider()
                                        .action(
                                                requireContext(),
                                                SettingsEnums
                                                        .ACTION_TRANSIT_ONBOARDING_TRANSIT_INITIAL_SETUP);
                            }
                            tryUpdateBulletPreferences();
                        });
        FragmentActivity activity = requireActivity();
        if (activity != null) {
            activity.setTitle(R.string.onboarding_introduction_title);
        }
        getFooterButton().setText(R.string.onboarding_get_started);
        getFooterButton().setOnClickListener(this::onGetStartedBtnClick);
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_START,
                        mEntrySourceViewModel.getEntrySourceValue());
    }

    private void tryUpdateBulletPreferences() {
        if (mPermissionsEnabled != null && mIsTransitLaunched != null) {
            Log.d(TAG, "Both data sources received. Updating bullet preferences.");
            boolean fromNotification =
                    mEntrySourceViewModel != null
                            && mEntrySourceViewModel.getEntrySourceValue()
                                    == ONBOARDING_SOURCE_TYPE.NOTIFICATION.getValue();
            updateBulletPreferences(mPermissionsEnabled, !fromNotification && mIsTransitLaunched);
            return;
        }
        Log.d(
                TAG,
                "Waiting for all data sources. Permissions: "
                        + mPermissionsEnabled
                        + ", TransitLaunched: "
                        + mIsTransitLaunched);
    }

    private void setPreviewVisible(boolean visible) {
        Preference preview = findPreference(KEY_PREVIEW);
        if (preview != null) {
            preview.setVisible(visible);
        }
    }

    private void updateBulletPreferences(boolean permissionsEnabled, boolean transitLaunched) {
        Log.d(TAG, "updateBulletPreferences: hiding progress");
        setProgressVisible(false);
        setFooterVisible(true);
        setPreviewVisible(true);
        if (findPreference(KEY_COMMUTE) == null) {
            BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
            preference.setKey(KEY_COMMUTE);
            preference.setIcon(R.drawable.dawn_ic_counter_1);
            preference.setTitle(R.string.onboarding_introduction_first_sentence_title);
            preference.setSummary(R.string.onboarding_introduction_first_sentence_content);
            preference.setSelectable(false);
            getPreferenceScreen().addPreference(preference);
        }
        BulletPreference location = findPreference(KEY_LOCATION);
        BulletPreference permission = findPreference(KEY_PERMISSION);
        BulletPreference transit = findPreference(KEY_TRANSIT);
        if (permissionsEnabled && (transitLaunched || isWorkProfile())) {
            Log.d(TAG, "skip both");
            if (permission != null) {
                getPreferenceScreen().removePreference(permission);
            }
            if (transit != null) {
                getPreferenceScreen().removePreference(transit);
            }
            if (location == null) {
                BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
                preference.setKey(KEY_LOCATION);
                preference.setIcon(R.drawable.dawn_ic_counter_2);
                preference.setTitle(R.string.onboarding_introduction_second_sentence_title);
                preference.setSummary(
                        R.string.onboarding_introduction_alternative_sentence_content);
                preference.setSelectable(false);
                getPreferenceScreen().addPreference(preference);
            }
        } else if (permissionsEnabled) {
            Log.d(TAG, "skip permissions");
            if (permission != null) {
                getPreferenceScreen().removePreference(permission);
            }
            if (location != null) {
                getPreferenceScreen().removePreference(location);
            }
            if (transit == null) {
                BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
                preference.setKey(KEY_TRANSIT);
                preference.setIcon(R.drawable.dawn_ic_counter_2);
                preference.setTitle(R.string.onboarding_introduction_third_sentence_title);
                preference.setSummary(R.string.onboarding_introduction_third_sentence_content);
                preference.setSelectable(false);
                getPreferenceScreen().addPreference(preference);
            }
        } else if (transitLaunched || isWorkProfile()) {
            Log.d(TAG, "skip transit");
            if (transit != null) {
                getPreferenceScreen().removePreference(transit);
            }
            if (location != null) {
                getPreferenceScreen().removePreference(location);
            }
            if (permission == null) {
                BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
                preference.setKey(KEY_PERMISSION);
                preference.setIcon(R.drawable.dawn_ic_counter_2);
                preference.setTitle(R.string.onboarding_introduction_second_sentence_title);
                preference.setSummary(R.string.onboarding_introduction_second_sentence_content);
                preference.setSelectable(false);
                getPreferenceScreen().addPreference(preference);
            }
        } else {
            Log.d(TAG, "skip none");
            if (location != null) {
                getPreferenceScreen().removePreference(location);
            }
            if (permission == null) {
                BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
                preference.setKey(KEY_PERMISSION);
                preference.setIcon(R.drawable.dawn_ic_counter_2);
                preference.setTitle(R.string.onboarding_introduction_second_sentence_title);
                preference.setSummary(R.string.onboarding_introduction_second_sentence_content);
                preference.setSelectable(false);
                getPreferenceScreen().addPreference(preference);
            }
            if (transit == null) {
                BulletPreference preference = new BulletPreference(requireContext(), null, 0, 0);
                preference.setKey(KEY_TRANSIT);
                preference.setIcon(R.drawable.dawn_ic_counter_3);
                preference.setTitle(R.string.onboarding_introduction_third_sentence_title);
                preference.setSummary(R.string.onboarding_introduction_third_sentence_content);
                preference.setSelectable(false);
                getPreferenceScreen().addPreference(preference);
            }
        }
    }

    private void onGetStartedBtnClick(View view) {
        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.main_content, new OnboardingAddressFragment(), TAG_ADDRESS)
                .addToBackStack(null)
                .commit();
    }

    @Override
    protected void onNetworkAvailable(boolean available) {
        Log.d(TAG, "onNetworkAvailable: " + available);
        mIsNetworkAvailable = available;
        getFooterButton().setEnabled(available);
        if (!available) {
            updateBulletPreferences(false, false);
        }
    }

    @Override
    protected void onNetworkRestored() {
        Log.d(TAG, "onNetworkRestored");
        if (mUserAddressesViewModel == null || mAccountInfoViewModel == null) {
            return;
        }
        mUserAddressesViewModel.init(
                (MainServiceRequester) requireActivity(), mAccountInfoViewModel);
        mDataStoreViewModel.init((MainServiceRequester) requireActivity());
    }
}
