/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.Manifest;
import android.accounts.Account;
import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.google.android.settings.dawn.MetricEventProperties.ONBOARDING_SOURCE_TYPE;
import com.google.android.settings.dawn.MetricEventProperties.SWITCH_STATE;

public class OnboardingPermissionsFragment extends CollapsingToolbarFooterBaseFragment {
    private static final String TAG = "OnboardingPermissionsFragment";
    private static final String KEY_ACCOUNT = "onboarding_account_preference";
    private static final String KEY_INTRODUCTION_CATEGORY =
            "onboarding_permissions_introduction_category";
    private static final String KEY_BACKGROUND_LOCATION = "onboarding_background_location_switch";
    private static final String KEY_MAPS_TIMELINE = "onboarding_maps_timeline_switch";
    private static final String DIALOG_ACTION_BACKGROUND_LOCATION_OFF =
            "dialog_action_background_location_off";
    private static final String DIALOG_ACTION_BACKGROUND_LOCATION_KEEP_ON =
            "dialog_action_background_location_keep_on";
    private static final String DIALOG_ACTION_LOCATION_ON = "dialog_action_location_on";
    private static final String DIALOG_ACTION_LOCATION_KEEP_OFF = "dialog_action_location_keep_off";
    private static final String DIALOG_ACTION_MAPS_TIMELINE_OFF = "dialog_action_maps_timeline_off";
    private static final String DIALOG_ACTION_MAPS_TIMELINE_KEEP_ON =
            "dialog_action_maps_timeline_keep_on";
    private static final String TAG_FINISH = "finish";
    private static final String TAG_TRANSIT = "transit";
    private static final String TAG_LOCATION_PERMISSION_BOTTOM_SHEET =
            "location_permission_bottom_sheet";
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";
    private static final String GMS_PACKAGE = "com.google.android.gms";
    private static final String ACTION_LOCATION_HISTORY_CONSENT =
            "com.google.android.settings.intelligence.action.LOCATION_HISTORY_CONSENT";
    private static final String EXTRA_ACCOUNT_INDEX = "EXTRA_ACCOUNT_INDEX";
    private static final String EXTRA_LH_DECISION = "LH_DECISION";
    private static final int LH_DECISION_CONSENTED = 1;
    private static final String ACTION_GMS_ACCOUNT_SETTINGS =
            "com.google.android.gms.accountsettings.VIEW_SETTINGS_0P";
    private static final String EXTRA_SCREEN_ID = "extra.screenId";
    private static final String EXTRA_ACCOUNT_NAME = "extra.accountName";
    // GMS account settings screen id for Timeline (location history); no public constant.
    private static final int SCREEN_ID_LOCATION_HISTORY = 227;
    private static final String LOCATION_HISTORY_STATUS_ON = "3";
    private static final String LOCATION_HISTORY_STATUS_CAN_CONSENT = "1";
    private static final long DOUBLE_CLICK_INTERVAL_MS = 1000L;
    private static final String EXTRA_SKIP_TRANSIT_FRAGMENT = "skip_transit_fragment";
    private static final String EXTRA_LAUNCHED_FROM_WALLET = "launched_from_wallet";
    private static final String EXTRA_ENTRY_SOURCE = "entry_source";
    // Result of SettingsIntelligence's transit onboarding when the user leaves the flow.
    private static final int RESULT_EXIT_ONBOARDING = 111; // ???

    private AccountInfoViewModel mAccountInfoViewModel;
    private Preference mAccountPref;
    ActivityResultLauncher<Intent> mBackgroundLocationActivityResultLauncher;
    private CustomizedButtonPreference mBackgroundLocationPreference;
    private DataStoreViewModel mDataStoreViewModel;
    ActivityResultLauncher<Intent> mLocationHistoryActivityResultLauncher;
    ActivityResultLauncher<Intent> mLocationHistoryConsentLauncher;
    ActivityResultLauncher<Intent> mLocationSettingActivityResultLauncher;
    private CustomizedButtonPreference mMapsTimelinePreference;
    ActivityResultLauncher<Intent> mTransitActivityResultLauncher;
    private LocationHistoryViewModel mViewModel;
    private boolean mIsLhConsented = false;
    boolean mInitialTLState = false;
    boolean mInitialBLState = false;
    private boolean mIsTransitSettingsLaunched = false;
    private long mLastClickTime = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        enableStatusNetworkLogic();
        for (String requestKey :
                new String[] {
                    DIALOG_ACTION_BACKGROUND_LOCATION_OFF,
                    DIALOG_ACTION_BACKGROUND_LOCATION_KEEP_ON,
                    DIALOG_ACTION_LOCATION_ON,
                    DIALOG_ACTION_LOCATION_KEEP_OFF,
                    DIALOG_ACTION_MAPS_TIMELINE_OFF,
                    DIALOG_ACTION_MAPS_TIMELINE_KEEP_ON
                }) {
            getParentFragmentManager()
                    .setFragmentResultListener(requestKey, this, this::onDialogFragmentResult);
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.d(TAG, "onCreatePreferences");
        addPreferencesFromResource(R.xml.onboarding_permissions);
        if (OnboardingUtils.isUiRefreshV2Enabled(requireContext())) {
            PreferenceScreen screen = getPreferenceScreen();
            Preference account = findPreference(KEY_ACCOUNT);
            Preference introductionCategory = findPreference(KEY_INTRODUCTION_CATEGORY);
            if (account != null && screen != null) {
                screen.removePreference(account);
            }
            if (introductionCategory != null && screen != null) {
                screen.removePreference(introductionCategory);
            }
        } else {
            mAccountPref = findPreference(KEY_ACCOUNT);
            if (mAccountPref != null) {
                mAccountPref.setSelectable(false);
            }
        }
        initBackgroundLocationPreference();
        initMapsTimelinePreference();
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");
        initActivityResultLauncher();
        Context context = requireContext();
        FragmentActivity activity = requireActivity();
        if (activity != null) {
            activity.setTitle(R.string.onboarding_confirm_permissions);
        }
        Button footerButton = getFooterButton();
        footerButton.setText(R.string.onboarding_button_next);
        footerButton.setAllowClickWhenDisabled(true);
        footerButton.setOnClickListener(v -> {
            if (footerButton.isEnabled()) {
                onNextBtnClick(v);
            } else {
                showDisabledButtonErrorDialog();
            }
        });
        footerButton.setEnabled(false);
        mViewModel = new ViewModelProvider(activity).get(LocationHistoryViewModel.class);
        mViewModel
                .getLocationHistoryStatus()
                .observe(
                        getViewLifecycleOwner(),
                        status -> {
                            Log.d(TAG, "LH responseData: " + status);
                            mIsLhConsented = LOCATION_HISTORY_STATUS_ON.equals(status);
                            if (mMapsTimelinePreference != null) {
                                mMapsTimelinePreference.setChecked(mIsLhConsented);
                            }
                            getFooterButton().setEnabled(areAllPermissionsEnabled());
                        });
        mViewModel.recordConsentImpression(OnboardingUtils.getActiveAccountIndex(requireContext()));
        if (!OnboardingUtils.isUiRefreshV2Enabled(context)) {
            mAccountInfoViewModel = new ViewModelProvider(activity).get(AccountInfoViewModel.class);
            mAccountInfoViewModel
                    .getSelectedAccountName()
                    .observe(
                            getViewLifecycleOwner(),
                            name -> {
                                if (mAccountPref != null) {
                                    mAccountPref.setTitle(name != null ? name : "no account set");
                                }
                            });
            mAccountInfoViewModel
                    .getSelectedAccountAvatarBitmap()
                    .observe(
                            getViewLifecycleOwner(),
                            bitmap -> {
                                if (mAccountPref == null) {
                                    return;
                                }
                                if (bitmap != null) {
                                    mAccountPref.setIcon(
                                            new BitmapDrawable(getResources(), bitmap));
                                    return;
                                }
                                Log.d(TAG, "use default icon");
                                Drawable accountIcon =
                                        OnboardingUtils.getIconForAccount(
                                                OnboardingUtils.getActiveAccount(context), context);
                                if (accountIcon != null) {
                                    mAccountPref.setIcon(accountIcon);
                                }
                            });
        }
        mDataStoreViewModel =
                new ViewModelProvider(requireActivity()).get(DataStoreViewModel.class);
        mDataStoreViewModel
                .getTransitSettingsLaunched()
                .observe(
                        getViewLifecycleOwner(),
                        launched -> {
                            Log.d(
                                    TAG,
                                    "Observer: transit settings launched value received: "
                                            + launched);
                            mIsTransitSettingsLaunched = "TRUE".equalsIgnoreCase(launched);
                        });
        setupBackgroundLocationPreference();
        setupMapsTimelinePreference();
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_PERMISSION_PAGE_VIEW);
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        addMenu();
        updatePreferences();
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
        if (mBackgroundLocationPreference != null) {
            boolean isChecked = mBackgroundLocationPreference.isChecked();
            Log.d(TAG, "onDestroyView, curBL: " + isChecked + ", initBL: " + mInitialBLState);
            if (isChecked != mInitialBLState) {
                getMetricsFeatureProvider()
                        .action(
                                requireContext(),
                                SettingsEnums
                                        .ACTION_TRANSIT_ONBOARDING_BACKGROUND_LOCATION_CHANGED_ON_EXIT,
                                toSwitchState(isChecked));
            }
        }
        if (mMapsTimelinePreference != null) {
            boolean isChecked = mMapsTimelinePreference.isChecked();
            Log.d(TAG, "onDestroyView, curTL: " + isChecked + ", initTL: " + mInitialTLState);
            if (isChecked != mInitialTLState) {
                getMetricsFeatureProvider()
                        .action(
                                requireContext(),
                                SettingsEnums
                                        .ACTION_TRANSIT_ONBOARDING_LOCATION_HISTORY_CHANGED_ON_EXIT,
                                toSwitchState(isChecked));
            }
        }
    }

    private static int toSwitchState(boolean isChecked) {
        return isChecked ? SWITCH_STATE.ON.getValue() : SWITCH_STATE.OFF.getValue();
    }

    private void onNextBtnClick(View view) {
        long now = SystemClock.elapsedRealtime();
        if (now - mLastClickTime < DOUBLE_CLICK_INTERVAL_MS) {
            Log.d(TAG, "Prevented double click on next button.");
            return;
        }
        mLastClickTime = now;
        if (!OnboardingUtils.isUiRefreshV2Enabled(requireContext())) {
            launchFallbackFragment();
            return;
        }
        Log.d(TAG, "launch transit intent");
        Intent intent = new Intent(OnboardingUtils.ACTION_TRANSIT_ONBOARDING);
        intent.setPackage(OnboardingUtils.SETTINGS_INTELLIGENCE_PACKAGE);
        intent.putExtra(EXTRA_SKIP_TRANSIT_FRAGMENT, mIsTransitSettingsLaunched || isWorkProfile());
        boolean launchedFromWallet = false;
        int entrySource = ONBOARDING_SOURCE_TYPE.UNKNOWN.getValue();
        if (requireActivity() instanceof OnboardingSettingsActivity) {
            OnboardingSettingsActivity activity = (OnboardingSettingsActivity) requireActivity();
            launchedFromWallet = activity.isLaunchedFromWallet();
            entrySource =
                    new ViewModelProvider(activity)
                            .get(EntrySourceViewModel.class)
                            .getEntrySourceValue();
        }
        intent.putExtra(EXTRA_LAUNCHED_FROM_WALLET, launchedFromWallet);
        intent.putExtra(EXTRA_ENTRY_SOURCE, entrySource);
        try {
            mTransitActivityResultLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Log.e(TAG, "Failed to launch transit onboarding activity, fallback to V1", e);
            launchFallbackFragment();
        }
    }

    private void launchFallbackFragment() {
        if (mIsTransitSettingsLaunched || isWorkProfile()) {
            Log.d(TAG, "launch finish fragment");
            launchFragment(new OnboardingFinishFragment(), TAG_FINISH);
        } else {
            Log.d(TAG, "launch transit fragment");
            launchFragment(new OnboardingTransitFragment(), TAG_TRANSIT);
        }
    }

    private void showDisabledButtonErrorDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.onboarding_permissions_error_dialog_title)
                .setMessage(R.string.onboarding_permissions_error_dialog_message)
                .setPositiveButton(R.string.onboarding_button_close, null)
                .show();
    }

    private void launchFragment(CollapsingToolbarFooterBaseFragment fragment, String tag) {
        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.main_content, fragment, tag)
                .addToBackStack(null)
                .commit();
    }

    void onDialogFragmentResult(String requestKey, Bundle result) {
        Log.d(TAG, "onDialogFragmentResult, action: " + requestKey);
        if (requestKey.equals(DIALOG_ACTION_BACKGROUND_LOCATION_OFF)) {
            launchMapsPermissionScreen();
        } else if (requestKey.equals(DIALOG_ACTION_BACKGROUND_LOCATION_KEEP_ON)) {
            if (mBackgroundLocationPreference != null) {
                getFooterButton().setEnabled(areAllPermissionsEnabled());
            }
        } else if (requestKey.equals(DIALOG_ACTION_LOCATION_ON)) {
            launchLocationSettingScreen();
        } else if (requestKey.equals(DIALOG_ACTION_LOCATION_KEEP_OFF)) {
            if (mBackgroundLocationPreference != null) {
                getFooterButton().setEnabled(areAllPermissionsEnabled());
            }
        } else if (requestKey.equals(DIALOG_ACTION_MAPS_TIMELINE_OFF)) {
            launchLocationHistoryControlScreen();
        } else if (requestKey.equals(DIALOG_ACTION_MAPS_TIMELINE_KEEP_ON)) {
            // As on stock, this result needs no action.
        }
    }

    private void updatePreferences() {
        if (mBackgroundLocationPreference != null) {
            mBackgroundLocationPreference.setChecked(isMapsBackgroundLocationOn());
            getFooterButton().setEnabled(areAllPermissionsEnabled());
        }
        if (mViewModel != null) {
            mViewModel.requestLocationHistoryStatus(
                    OnboardingUtils.getActiveAccountIndex(requireContext()));
        }
    }

    private void setupBackgroundLocationPreference() {
        if (mBackgroundLocationPreference == null) {
            return;
        }
        Context context = requireContext();
        mInitialBLState = isMapsBackgroundLocationOn();
        mBackgroundLocationPreference.setChecked(mInitialBLState);
        getFooterButton().setEnabled(areAllPermissionsEnabled());
        mBackgroundLocationPreference.setOnClickListener(v -> {
            boolean isChecked = mBackgroundLocationPreference.isChecked();
            Log.d(TAG, "setupBackgroundLocationPreference, isChecked: " + isChecked);
            if (isChecked) {
                showDisableBackgroundLocationDialog();
            } else if (!OnboardingUtils.isMapsInstalled(context)) {
                redirectToPlayStore(MAPS_PACKAGE);
            } else if (!OnboardingUtils.isLocationEnabled(context)) {
                showEnableLocationSettingDialog();
            } else if (!OnboardingUtils.hasFineLocationPermission(context)
                    || !OnboardingUtils.hasBackgroundLocationPermission(context)) {
                showLocationPermissionBottomSheet();
            } else {
                mBackgroundLocationPreference.setChecked(true);
                getFooterButton().setEnabled(areAllPermissionsEnabled());
            }
        });
    }

    private void showLocationPermissionBottomSheet() {
        new LocationPermissionBottomSheet()
                .show(
                        requireActivity().getSupportFragmentManager(),
                        TAG_LOCATION_PERMISSION_BOTTOM_SHEET);
    }

    private void setupMapsTimelinePreference() {
        if (mMapsTimelinePreference == null) {
            return;
        }
        mInitialTLState = isMapsTimelineOn();
        mMapsTimelinePreference.setChecked(mInitialTLState);
        mMapsTimelinePreference.setOnClickListener(v -> {
            boolean isChecked = mMapsTimelinePreference.isChecked();
            Log.d(TAG, "setupMapsTimelinePreference, isChecked: " + isChecked);
            if (isChecked) {
                showDisableMapsTimelineDialog();
            } else if (canShowLHConsent()) {
                if (mLocationHistoryConsentLauncher != null) {
                    Intent intent = new Intent(ACTION_LOCATION_HISTORY_CONSENT);
                    intent.putExtra(
                            EXTRA_ACCOUNT_INDEX,
                            OnboardingUtils.getActiveAccountIndex(requireContext()));
                    mLocationHistoryConsentLauncher.launch(intent);
                }
            } else {
                launchLocationHistoryControlScreen();
            }
        });
    }

    private boolean isMapsBackgroundLocationOn() {
        Context context = requireContext();
        boolean isLocationEnabled = OnboardingUtils.isLocationEnabled(context);
        boolean hasFineLocationPermission = OnboardingUtils.hasFineLocationPermission(context);
        boolean hasBackgroundLocationPermission =
                OnboardingUtils.hasBackgroundLocationPermission(context);
        Log.d(
                TAG,
                "isMapsBackgroundLocationOn, isLocationEnabled: "
                        + isLocationEnabled
                        + ", FLP: "
                        + hasFineLocationPermission
                        + ", BLP: "
                        + hasBackgroundLocationPermission);
        return isLocationEnabled && hasFineLocationPermission && hasBackgroundLocationPermission;
    }

    private boolean isMapsTimelineOn() {
        String status = mViewModel.getLocationHistoryStatus().getValue();
        Log.d(TAG, "isMapsTimelineOn, current locationHistoryStatus：" + status);
        return LOCATION_HISTORY_STATUS_ON.equals(status);
    }

    private void redirectToPlayStore(String packageName) {
        try {
            startActivity(
                    new Intent(
                            Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageName)));
        } catch (ActivityNotFoundException e) {
            startActivity(
                    new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(
                                    "https://play.google.com/store/apps/details?id="
                                            + packageName)));
        }
    }

    private boolean canShowLHConsent() {
        String status = mViewModel.getLocationHistoryStatus().getValue();
        Log.d(TAG, "canShowLHConsent, current locationHistoryStatus：" + status);
        return LOCATION_HISTORY_STATUS_CAN_CONSENT.equals(status);
    }

    private void showDisableBackgroundLocationDialog() {
        Log.d(TAG, "showDisableBackgroundLocationDialog");
        AlertDialogFragment.show(
                this,
                R.string.onboarding_background_location_dialog_title,
                R.string.onboarding_background_location_dialog_message,
                R.string.onboarding_background_location_dialog_positive,
                android.R.string.cancel,
                DIALOG_ACTION_BACKGROUND_LOCATION_OFF,
                DIALOG_ACTION_BACKGROUND_LOCATION_KEEP_ON);
    }

    private void showEnableLocationSettingDialog() {
        Log.d(TAG, "showEnableLocationSettingDialog");
        AlertDialogFragment.show(
                this,
                R.string.onboarding_enable_location_dialog_title,
                R.string.onboarding_enable_location_dialog_message,
                R.string.onboarding_enable_location_dialog_positive,
                android.R.string.cancel,
                DIALOG_ACTION_LOCATION_ON,
                DIALOG_ACTION_LOCATION_KEEP_OFF);
    }

    private void showDisableMapsTimelineDialog() {
        Log.d(TAG, "showDisableMapsTimelineDialog");
        AlertDialogFragment.show(
                this,
                R.string.onboarding_maps_timeline_dialog_title,
                R.string.onboarding_maps_timeline_dialog_message,
                R.string.onboarding_permission_dialog_positive,
                R.string.onboarding_permission_dialog_negative,
                DIALOG_ACTION_MAPS_TIMELINE_OFF,
                DIALOG_ACTION_MAPS_TIMELINE_KEEP_ON);
    }

    private void launchMapsPermissionScreen() {
        Log.d(TAG, "launchMapsPermissionScreen");
        mBackgroundLocationActivityResultLauncher.launch(
                new Intent(Intent.ACTION_MANAGE_APP_PERMISSION)
                        .setPackage(
                                requireContext()
                                        .getPackageManager()
                                        .getPermissionControllerPackageName())
                        .putExtra(
                                Intent.EXTRA_PERMISSION_GROUP_NAME,
                                Manifest.permission_group.LOCATION)
                        .putExtra(Intent.EXTRA_PACKAGE_NAME, MAPS_PACKAGE)
                        .putExtra(Intent.EXTRA_USER, Process.myUserHandle()));
    }

    private void launchLocationSettingScreen() {
        Log.d(TAG, "launchLocationSettingScreen");
        mLocationSettingActivityResultLauncher.launch(
                new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private void launchLocationHistoryControlScreen() {
        Log.d(TAG, "launchLocationHistoryControlScreen");
        Account activeAccount = OnboardingUtils.getActiveAccount(requireContext());
        if (activeAccount != null) {
            mLocationHistoryActivityResultLauncher.launch(
                    new Intent(ACTION_GMS_ACCOUNT_SETTINGS)
                            .setPackage(GMS_PACKAGE)
                            .putExtra(EXTRA_SCREEN_ID, SCREEN_ID_LOCATION_HISTORY)
                            .putExtra(EXTRA_ACCOUNT_NAME, activeAccount.name));
        }
    }

    private void initActivityResultLauncher() {
        mLocationSettingActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, location setting result");
                            Context context = requireContext();
                            if (!OnboardingUtils.isLocationEnabled(context)) {
                                if (mBackgroundLocationPreference != null) {
                                    mBackgroundLocationPreference.setChecked(false);
                                }
                                getFooterButton().setEnabled(false);
                            } else if (!OnboardingUtils.hasFineLocationPermission(context)
                                    || !OnboardingUtils.hasBackgroundLocationPermission(context)) {
                                showLocationPermissionBottomSheet();
                            } else {
                                mBackgroundLocationPreference.setChecked(true);
                                getFooterButton().setEnabled(areAllPermissionsEnabled());
                            }
                        });
        mBackgroundLocationActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, background location result");
                            requireContext();
                            if (mBackgroundLocationPreference != null) {
                                mBackgroundLocationPreference.setChecked(
                                        isMapsBackgroundLocationOn());
                            }
                            getFooterButton().setEnabled(areAllPermissionsEnabled());
                        });
        mLocationHistoryActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> Log.d(TAG, "onActivityResult, location history result"));
        mLocationHistoryConsentLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, location history consent result");
                            if (result.getResultCode() != Activity.RESULT_OK
                                    || result.getData() == null) {
                                return;
                            }
                            int decision = result.getData().getIntExtra(EXTRA_LH_DECISION, -1);
                            Log.d(TAG, "onActivityResult, decision: " + decision);
                            if (mMapsTimelinePreference != null) {
                                mMapsTimelinePreference.setChecked(
                                        decision == LH_DECISION_CONSENTED);
                            }
                        });
        mTransitActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            if (result == null) {
                                return;
                            }
                            int resultCode = result.getResultCode();
                            FragmentActivity activity = getActivity();
                            if (!(activity instanceof OnboardingSettingsActivity)) {
                                return;
                            }
                            if (resultCode == Activity.RESULT_OK) {
                                Log.d(TAG, "Transit completed. Finishing onboarding.");
                                ((OnboardingSettingsActivity) activity).finishOnboarding();
                            } else if (resultCode == RESULT_EXIT_ONBOARDING) {
                                Log.d(TAG, "User exited onboarding. Just finishing activity.");
                                activity.finish();
                            }
                        });
    }

    private boolean areAllPermissionsEnabled() {
        return isMapsTimelineOn() && isMapsBackgroundLocationOn();
    }

    @Override
    protected void onNetworkAvailable(boolean available) {
        Log.d(TAG, "onNetworkAvailable: " + available);
        if (mMapsTimelinePreference != null) {
            mMapsTimelinePreference.setEnabled(available);
        }
    }

    private void initBackgroundLocationPreference() {
        mBackgroundLocationPreference = findPreference(KEY_BACKGROUND_LOCATION);
        mBackgroundLocationPreference.setButtonText(
                getContext().getString(R.string.onboarding_background_location_button));
        mBackgroundLocationPreference.setPositiveTitleText(
                getContext().getString(R.string.onboarding_background_location_positive_title));
        mBackgroundLocationPreference.setNegativeTitleText(
                getContext().getString(R.string.onboarding_background_location_negative_title));
        mBackgroundLocationPreference.setPositiveContentText(
                getContext().getString(R.string.onboarding_background_location_positive_content));
        mBackgroundLocationPreference.setNegativeContentText(
                getContext().getString(R.string.onboarding_background_location_negative_content));
    }

    private void initMapsTimelinePreference() {
        mMapsTimelinePreference = findPreference(KEY_MAPS_TIMELINE);
        mMapsTimelinePreference.setButtonText(
                getContext().getString(R.string.onboarding_maps_timeline_button));
        mMapsTimelinePreference.setPositiveTitleText(
                getContext().getString(R.string.onboarding_maps_timeline_positive_title));
        mMapsTimelinePreference.setNegativeTitleText(
                getContext().getString(R.string.onboarding_maps_timeline_negative_title));
        mMapsTimelinePreference.setPositiveContentText(
                getContext().getString(R.string.onboarding_maps_timeline_positive_content));
        mMapsTimelinePreference.setNegativeContentText(
                getContext().getString(R.string.onboarding_maps_timeline_negative_content));
    }
}
