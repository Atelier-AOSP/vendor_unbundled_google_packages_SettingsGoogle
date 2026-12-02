/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.accounts.Account;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.Preference;

import com.android.settings.accounts.AddAccountSettings;
import com.android.settingslib.HelpUtils;
import com.android.settingslib.widget.IllustrationPreference;
import com.android.settingslib.widget.TopIntroPreference;

import com.google.android.settings.dawn.MetricEventProperties.ADDRESS_CHANGE_STATUS;
import com.google.android.settings.dawn.MetricEventProperties.ADDRESS_EXISTENCE_STATUS;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class OnboardingAddressFragment extends CollapsingToolbarFooterBaseFragment {
    private static final String TAG = "OnboardingAddressFragment";
    private static final String KEY_INTRODUCTION = "onboarding_address_introduction";
    private static final String KEY_PREVIEW = "onboarding_address_preview";
    private static final String KEY_ACCOUNT = "onboarding_account_preference";
    private static final String KEY_HOME_ADDRESS = "onboarding_home_address";
    private static final String KEY_WORK_ADDRESS = "onboarding_work_address";
    private static final String TAG_FINISH = "finish";
    private static final String TAG_TRANSIT = "transit";
    private static final String TAG_PERMISSION = "permission";
    private static final String NO_ADDRESS = "NO_ADDRESS";
    private static final String LOCATION_HISTORY_STATUS_ON = "3";
    private static final String GMS_PACKAGE = "com.google.android.gms";
    private static final String ACTION_GMS_ACCOUNT_SETTINGS =
            "com.google.android.gms.accountsettings.VIEW_SETTINGS_0P";
    private static final String EXTRA_SCREEN_ID = "extra.screenId";
    private static final String EXTRA_ACCOUNT_NAME = "extra.accountName";
    private static final String EXTRA_RESULT_PERSISTENCE_KEY = "result.persistenceKey";
    private static final String EXTRA_ACCOUNT_TYPES = "account_types";
    // GMS account settings screen ids for the home and work address editors; no public constants.
    private static final int SCREEN_ID_HOME_ADDRESS = 10759;
    private static final int SCREEN_ID_WORK_ADDRESS = 10760;

    private AccountInfoViewModel mAccountInfoViewModel;
    private String[] mAccountItems;
    Preference mAccountPref;
    private ActivityResultLauncher<Intent> mAddAccountActivityResultLauncher;
    IllustrationPreference mAddressPreviewPref;
    private Account[] mCurrentAccounts;
    private DataStoreViewModel mDataStoreViewModel;
    Preference mHomeAddrPref;
    ActivityResultLauncher<Intent> mHomeAddressActivityResultLauncher;
    private LocationHistoryViewModel mLocationHistoryViewModel;
    private int mSelectIndex;
    private UserAddressesViewModel mUserAddressViewModel;
    Preference mWorkAddrPref;
    private ActivityResultLauncher<Intent> mWorkAddressActivityResultLauncher;
    private boolean mInitialPermissionsEnabled = false;
    private boolean mIsHomeAddressAdded = false;
    boolean mIsHomeAddressConfirmed = false;
    private boolean mIsWorkAddressAdded = false;
    private boolean mIsWorkAddressConfirmed = false;
    private boolean mIsNetworkAvailable = false;
    private boolean mTriggerByAccountChange = false;
    private boolean mIsTransitSettingsLaunched = false;
    private boolean mInitialAddressMetricRecorded = false;
    boolean mHasHomeAddressLoaded = false;
    private boolean mHasWorkAddressLoaded = false;
    boolean mPendingHomeAddressConfirmation = false;
    private boolean mPendingWorkAddressConfirmation = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableStatusNetworkLogic();
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Log.d(TAG, "onCreatePreferences");
        addPreferencesFromResource(R.xml.onboarding_address);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated");
        initActivityResultLauncher();
        FragmentActivity activity = requireActivity();
        if (activity != null) {
            activity.setTitle(R.string.onboarding_set_location);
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
        TopIntroPreference introduction = findPreference(KEY_INTRODUCTION);
        introduction.setLearnMoreText(
                requireContext().getString(R.string.onboarding_address_introduction_link));
        introduction.setLearnMoreAction(v -> openLearnMorePage());
        mAddressPreviewPref = findPreference(KEY_PREVIEW);
        Context context = requireContext();
        mAccountPref = findPreference(KEY_ACCOUNT);
        if (OnboardingUtils.getAccounts(context).length > 1) {
            mAccountPref.setSelectable(true);
            mAccountPref.setOnPreferenceClickListener(preference -> {
                showAccountPicker(
                        OnboardingUtils.getAccountsName(context),
                        OnboardingUtils.getActiveAccount(context).name);
                return true;
            });
        } else {
            mAccountPref.setSelectable(false);
        }
        mHomeAddrPref = findPreference(KEY_HOME_ADDRESS);
        mHomeAddrPref.setWidgetLayoutResource(R.layout.preference_widget_add);
        mHomeAddrPref.setOnPreferenceClickListener(preference -> {
            Log.d(TAG, "launch home address edit screen");
            Account activeAccount = OnboardingUtils.getActiveAccount(context);
            if (activeAccount != null) {
                launchAddressEditScreen(
                        activeAccount.name,
                        SCREEN_ID_HOME_ADDRESS,
                        mHomeAddressActivityResultLauncher);
            }
            return true;
        });
        mWorkAddrPref = findPreference(KEY_WORK_ADDRESS);
        mWorkAddrPref.setWidgetLayoutResource(R.layout.preference_widget_add);
        mWorkAddrPref.setOnPreferenceClickListener(preference -> {
            Log.d(TAG, "launch work address edit screen");
            Account activeAccount = OnboardingUtils.getActiveAccount(context);
            if (activeAccount != null) {
                launchAddressEditScreen(
                        activeAccount.name,
                        SCREEN_ID_WORK_ADDRESS,
                        mWorkAddressActivityResultLauncher);
            }
            return true;
        });
        mUserAddressViewModel =
                new ViewModelProvider(requireActivity()).get(UserAddressesViewModel.class);
        mLocationHistoryViewModel =
                new ViewModelProvider(requireActivity()).get(LocationHistoryViewModel.class);
        mAccountInfoViewModel =
                new ViewModelProvider(requireActivity()).get(AccountInfoViewModel.class);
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
                            mIsTransitSettingsLaunched = launched != null;
                        });
        mUserAddressViewModel
                .getHomeAddress()
                .observe(getViewLifecycleOwner(), data -> onHomeAddressChanged(context, data));
        mUserAddressViewModel
                .getWorkAddress()
                .observe(getViewLifecycleOwner(), data -> onWorkAddressChanged(context, data));
        mLocationHistoryViewModel
                .getLocationHistoryStatus()
                .observe(
                        getViewLifecycleOwner(),
                        status -> {
                            Log.d(TAG, "receive location history status: " + status);
                            if (mTriggerByAccountChange) {
                                mTriggerByAccountChange = false;
                                mLocationHistoryViewModel.setInitialPermissionsEnabled(
                                        LOCATION_HISTORY_STATUS_ON.equals(status)
                                                && OnboardingUtils.isLocationEnabled(context)
                                                && OnboardingUtils.hasFineLocationPermission(
                                                        context)
                                                && OnboardingUtils.hasBackgroundLocationPermission(
                                                        context));
                            }
                        });
        mLocationHistoryViewModel
                .getIsInitialPermissionsEnabled()
                .observe(
                        getViewLifecycleOwner(),
                        enabled -> {
                            Log.d(TAG, "skip permissions screen: " + enabled);
                            mInitialPermissionsEnabled = enabled;
                        });
        mAccountInfoViewModel
                .getSelectedAccountName()
                .observe(
                        getViewLifecycleOwner(),
                        name -> {
                            if (mAccountPref != null && name != null) {
                                mAccountPref.setTitle(name);
                            } else {
                                Log.w(TAG, "no account set");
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
                                mAccountPref.setIcon(new BitmapDrawable(getResources(), bitmap));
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
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_ADDRESS_PAGE_VIEW);
    }

    private void onHomeAddressChanged(Context context, AddressData addressData) {
        if (addressData == null) {
            return;
        }
        mIsHomeAddressAdded = addressData.status != AddressData.Status.EMPTY;
        Log.d(TAG, "mIsHomeAddressAdded: " + mIsHomeAddressAdded);
        Log.d(TAG, "mHasHomeAddressLoaded: " + mHasHomeAddressLoaded);
        if (!mHasHomeAddressLoaded) {
            mHasHomeAddressLoaded = true;
            checkAndRecordInitialAddressStatus();
        }
        if (mHomeAddrPref != null) {
            if (mPendingHomeAddressConfirmation) {
                if (isAddressChanged(addressData, mHomeAddrPref)) {
                    logAddressChanged(context, ADDRESS_CHANGE_STATUS.HOME_CHANGED);
                    Log.d(TAG, "home address changed");
                }
                if (isAddressResolved(addressData)) {
                    mPendingHomeAddressConfirmation = false;
                }
            }
            updateAddressPreference(mHomeAddrPref, addressData);
        }
        updateFooterButtonAndIllustration();
    }

    private void onWorkAddressChanged(Context context, AddressData addressData) {
        if (addressData == null) {
            return;
        }
        mIsWorkAddressAdded = addressData.status != AddressData.Status.EMPTY;
        Log.d(TAG, "mIsWorkAddressAdded: " + mIsWorkAddressAdded);
        Log.d(TAG, "mHasWorkAddressLoaded: " + mHasWorkAddressLoaded);
        if (!mHasWorkAddressLoaded) {
            mHasWorkAddressLoaded = true;
            checkAndRecordInitialAddressStatus();
        }
        if (mWorkAddrPref != null) {
            if (mPendingWorkAddressConfirmation) {
                if (isAddressChanged(addressData, mWorkAddrPref)) {
                    logAddressChanged(context, ADDRESS_CHANGE_STATUS.WORK_CHANGED);
                    Log.d(TAG, "work address changed");
                }
                if (isAddressResolved(addressData)) {
                    mPendingWorkAddressConfirmation = false;
                }
            }
            updateAddressPreference(mWorkAddrPref, addressData);
        }
        updateFooterButtonAndIllustration();
    }

    private static boolean isAddressChanged(AddressData addressData, Preference preference) {
        if (addressData.status != AddressData.Status.SUCCESS) {
            return false;
        }
        String address = addressData.address != null ? addressData.address : NO_ADDRESS;
        CharSequence summary = preference.getSummary();
        return summary != null
                && !address.equals(summary.toString())
                && !address.equals(NO_ADDRESS);
    }

    private static boolean isAddressResolved(AddressData addressData) {
        return addressData.status == AddressData.Status.SUCCESS
                || addressData.status == AddressData.Status.EMPTY;
    }

    private void logAddressChanged(Context context, ADDRESS_CHANGE_STATUS status) {
        getMetricsFeatureProvider()
                .action(
                        context,
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_ADDRESS_EDIT_COMPLETE,
                        status.getValue());
    }

    private static void updateAddressPreference(Preference preference, AddressData addressData) {
        switch (addressData.status) {
            case SUCCESS:
                preference.setSummary(addressData.address);
                preference.setWidgetLayoutResource(R.layout.preference_widget_edit);
                break;
            case EMPTY:
                preference.setSummary(R.string.onboarding_add_location);
                preference.setWidgetLayoutResource(R.layout.preference_widget_add);
                break;
            case ERROR_CANNOT_FETCH:
                preference.setSummary("");
                preference.setWidgetLayoutResource(R.layout.preference_widget_edit);
                break;
        }
    }

    private void updateFooterButtonAndIllustration() {
        getFooterButton()
                .setEnabled(mIsNetworkAvailable && mIsHomeAddressAdded && mIsWorkAddressAdded);
        updateIllustration();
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

    private void checkAndRecordInitialAddressStatus() {
        if (!mHasHomeAddressLoaded || !mHasWorkAddressLoaded) {
            return;
        }
        TopIntroPreference introduction = findPreference(KEY_INTRODUCTION);
        if (introduction != null) {
            introduction.setTitle(
                    mIsHomeAddressAdded || mIsWorkAddressAdded
                            ? R.string.onboarding_address_confirm_introduction
                            : R.string.onboarding_address_introduction);
        }
        if (mInitialAddressMetricRecorded) {
            return;
        }
        recordInitialAddressStatus(mIsHomeAddressAdded, mIsWorkAddressAdded);
        mInitialAddressMetricRecorded = true;
    }

    private void recordInitialAddressStatus(boolean hasHomeAddress, boolean hasWorkAddress) {
        ADDRESS_EXISTENCE_STATUS status;
        if (hasHomeAddress && hasWorkAddress) {
            status = ADDRESS_EXISTENCE_STATUS.BOTH;
        } else if (hasHomeAddress) {
            status = ADDRESS_EXISTENCE_STATUS.HOME_ONLY;
        } else if (hasWorkAddress) {
            status = ADDRESS_EXISTENCE_STATUS.WORK_ONLY;
        } else {
            status = ADDRESS_EXISTENCE_STATUS.NONE;
        }
        getMetricsFeatureProvider()
                .action(
                        requireContext(),
                        SettingsEnums.ACTION_TRANSIT_ONBOARDING_ADDRESSES_INITIAL_EXIST,
                        status.getValue());
        Log.d(TAG, "XXX_INITIAL_STATUS recorded as " + status.name());
    }

    void resetAddressLoadingState() {
        Log.d(TAG, "Resetting state for account change.");
        mHasHomeAddressLoaded = false;
        mHasWorkAddressLoaded = false;
        mIsHomeAddressConfirmed = false;
        mIsWorkAddressConfirmed = false;
    }

    void showAccountPicker(String[] accountNames, String activeAccountName) {
        Log.d(TAG, "showAccountPicker");
        if (accountNames == null || accountNames.length == 0) {
            throw new IllegalArgumentException("List of accounts must not be empty");
        }
        List<String> items = new ArrayList<>(Arrays.asList(accountNames));
        items.add(getString(R.string.onboarding_add_account));
        mAccountItems = items.toArray(accountNames);
        for (int i = 0; i < accountNames.length; i++) {
            if (TextUtils.equals(accountNames[i], activeAccountName)) {
                mSelectIndex = i;
                Log.d(TAG, "showAccountPicker, initial index: " + mSelectIndex);
                break;
            }
        }
        new AlertDialog.Builder(requireActivity())
                .setTitle(R.string.onboarding_choose_account)
                .setSingleChoiceItems(
                        mAccountItems,
                        mSelectIndex,
                        (dialog, which) -> {
                            mSelectIndex = which;
                            Log.d(TAG, "select index: " + mSelectIndex);
                        })
                .setPositiveButton(
                        android.R.string.ok,
                        (dialog, which) -> onAccountPicked(accountNames.length))
                .setNegativeButton(android.R.string.cancel, null)
                .create()
                .show();
    }

    private void onAccountPicked(int accountCount) {
        Context context = requireContext();
        int currentIndex = OnboardingUtils.getActiveAccountIndex(context);
        Log.d(
                TAG,
                "showAccountPicker, mSelectIndex: "
                        + mSelectIndex
                        + ", currentIndex: "
                        + currentIndex);
        if (mSelectIndex == currentIndex) {
            return;
        }
        if (mSelectIndex >= accountCount) {
            mCurrentAccounts = OnboardingUtils.getAccounts(context);
            launchAddAccountScreen();
            return;
        }
        Account account =
                new Account(mAccountItems[mSelectIndex], OnboardingUtils.ACCOUNT_TYPE_GOOGLE);
        OnboardingUtils.setActiveAccount(account);
        mAccountInfoViewModel.fetchAccountAvatar(account.name);
        resetAddressLoadingState();
        int activeIndex = OnboardingUtils.getActiveAccountIndex(context);
        Log.d(TAG, "showAccountPicker, active index: " + activeIndex);
        mTriggerByAccountChange = true;
        mLocationHistoryViewModel.requestLocationHistoryStatus(activeIndex);
        mUserAddressViewModel.requestHomeAddress(activeIndex, null);
        mUserAddressViewModel.requestWorkAddress(activeIndex, null);
    }

    private void showDisabledButtonErrorDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.onboarding_address_error_dialog_title)
                .setMessage(R.string.onboarding_address_error_dialog_message)
                .setPositiveButton(R.string.onboarding_button_close, null)
                .show();
    }

    private void onNextBtnClick(View view) {
        if (!mInitialPermissionsEnabled) {
            Log.d(TAG, "launch permission fragment");
            launchFragment(new OnboardingPermissionsFragment(), TAG_PERMISSION);
        } else if (mIsTransitSettingsLaunched || isWorkProfile()) {
            Log.d(TAG, "launch finish fragment");
            launchFragment(new OnboardingFinishFragment(), TAG_FINISH);
        } else {
            Log.d(TAG, "launch transit fragment");
            launchFragment(new OnboardingTransitFragment(), TAG_TRANSIT);
        }
    }

    private void launchFragment(CollapsingToolbarFooterBaseFragment fragment, String tag) {
        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.main_content, fragment, tag)
                .addToBackStack(null)
                .commit();
    }

    void launchAddressEditScreen(
            String accountName, int screenId, ActivityResultLauncher<Intent> launcher) {
        launcher.launch(
                new Intent(ACTION_GMS_ACCOUNT_SETTINGS)
                        .setPackage(GMS_PACKAGE)
                        .putExtra(EXTRA_SCREEN_ID, screenId)
                        .putExtra(EXTRA_ACCOUNT_NAME, accountName));
    }

    private void openLearnMorePage() {
        Intent intent = new Intent();
        intent.setAction(Intent.ACTION_VIEW);
        intent.setData(
                HelpUtils.uriWithAddedParameters(
                        requireContext(),
                        Uri.parse(getString(R.string.learn_more_url_home_and_work_address))));
        startActivity(intent);
    }

    private void launchAddAccountScreen() {
        Intent intent = new Intent(Settings.ACTION_ADD_ACCOUNT);
        intent.setClass(requireContext(), AddAccountSettings.class);
        intent.putExtra(EXTRA_ACCOUNT_TYPES, new String[] {OnboardingUtils.ACCOUNT_TYPE_GOOGLE});
        mAddAccountActivityResultLauncher.launch(intent);
    }

    private void updateActiveAccount() {
        Account[] accounts = OnboardingUtils.getAccounts(requireContext());
        if (accounts == null
                || mCurrentAccounts == null
                || accounts.length - mCurrentAccounts.length != 1) {
            return;
        }
        for (int i = 0; i < mCurrentAccounts.length; i++) {
            if (!TextUtils.equals(accounts[i].name, mCurrentAccounts[i].name)) {
                return;
            }
        }
        Account newAccount = accounts[mCurrentAccounts.length];
        OnboardingUtils.setActiveAccount(newAccount);
        if (mAccountInfoViewModel != null) {
            mAccountInfoViewModel.fetchAccountAvatar(newAccount.name);
        }
    }

    private void initActivityResultLauncher() {
        mAddAccountActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, add account result");
                            Context context = requireContext();
                            updateActiveAccount();
                            resetAddressLoadingState();
                            mTriggerByAccountChange = true;
                            mLocationHistoryViewModel.requestLocationHistoryStatus(
                                    OnboardingUtils.getActiveAccountIndex(context));
                            mUserAddressViewModel.requestHomeAddress(
                                    OnboardingUtils.getActiveAccountIndex(context), null);
                            mUserAddressViewModel.requestWorkAddress(
                                    OnboardingUtils.getActiveAccountIndex(context), null);
                        });
        mHomeAddressActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, home address edit result");
                            mIsHomeAddressConfirmed = true;
                            mPendingHomeAddressConfirmation = true;
                            String versionInfo = getVersionInfo(result);
                            mUserAddressViewModel.requestHomeAddress(
                                    OnboardingUtils.getActiveAccountIndex(requireContext()),
                                    versionInfo);
                        });
        mWorkAddressActivityResultLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            Log.d(TAG, "onActivityResult, work address edit result");
                            mIsWorkAddressConfirmed = true;
                            mPendingWorkAddressConfirmation = true;
                            String versionInfo = getVersionInfo(result);
                            mUserAddressViewModel.requestWorkAddress(
                                    OnboardingUtils.getActiveAccountIndex(requireContext()),
                                    versionInfo);
                        });
    }

    private static String getVersionInfo(ActivityResult result) {
        if (result == null || result.getData() == null) {
            return null;
        }
        Bundle extras = result.getData().getExtras();
        if (extras == null) {
            return null;
        }
        String versionInfo = extras.getString(EXTRA_RESULT_PERSISTENCE_KEY);
        Log.d(TAG, "versionInfo: " + versionInfo);
        return versionInfo;
    }

    private void updateIllustration() {
        if (mAddressPreviewPref == null) {
            return;
        }
        if (mIsHomeAddressAdded
                && mIsHomeAddressConfirmed
                && mIsWorkAddressAdded
                && mIsWorkAddressConfirmed) {
            mAddressPreviewPref.setLottieAnimationResId(R.raw.dawn_setuphomeandwork_success);
        } else {
            mAddressPreviewPref.setImageDrawable(
                    requireContext().getDrawable(R.drawable.dawn_setup_home_work));
        }
    }

    @Override
    protected void onNetworkAvailable(boolean available) {
        Log.d(TAG, "onNetworkAvailable: " + available);
        mIsNetworkAvailable = available;
        getFooterButton().setEnabled(available && mIsHomeAddressAdded && mIsWorkAddressAdded);
        if (mAccountPref != null) {
            mAccountPref.setEnabled(available);
        }
        if (mHomeAddrPref != null) {
            mHomeAddrPref.setEnabled(available);
        }
        if (mWorkAddrPref != null) {
            mWorkAddrPref.setEnabled(available);
        }
    }

    @Override
    protected void onNetworkRestored() {
        Log.d(TAG, "onNetworkRestored");
        if (mUserAddressViewModel == null || mAccountInfoViewModel == null) {
            return;
        }
        mUserAddressViewModel.init((MainServiceRequester) requireActivity(), mAccountInfoViewModel);
    }
}
