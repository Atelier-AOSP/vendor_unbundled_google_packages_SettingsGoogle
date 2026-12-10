/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;
import com.android.settingslib.widget.SettingsThemeHelper;

import com.google.android.settings.R;
import com.google.common.base.Verify;
import com.google.common.collect.ImmutableList;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Activity for configuring apps that bypass Pixel VPN. */
public final class AppBypassActivity extends CollapsingToolbarBaseActivity
        implements AppBypassAdapterCallback {
    private static final String TAG = "AppBypassActivity";
    private static final String WILDLIFE_PACKAGE_NAME = "com.google.android.apps.privacy.wildlife";
    private static final String EXTRA_IGNORE_VPN_FOR_CARRIER_APPS = "ignore_vpn_for_carrier_apps";
    private static final String EXTRA_APP_BYPASS_LIST =
            "com.google.android.wildlife.extra.APP_BYPASS_LIST";
    private static final int REQUEST_CODE_CARRIER_APPS_BOTTOM_SHEET = 100; // ???

    @VisibleForTesting static final String APP_BYPASS_COUNT = "count";

    @VisibleForTesting AppBypassViewModel mViewModel;
    @VisibleForTesting AppBypassBaseAdapter mEnabledAdapter;
    @VisibleForTesting AppBypassBaseAdapter mCandidateAdapter;

    private Switch mCarrierAppBypassSwitch;
    private TextView mCarrierAppsSuggestionChip;
    private boolean mIsAdvancedVpnSupported;
    private boolean mIsShowBottomSheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mIsAdvancedVpnSupported =
                FeatureFactory.getFeatureFactory()
                        .getAdvancedVpnFeatureProvider()
                        .isAdvancedVpnSupported(this);
        if (!mIsAdvancedVpnSupported) {
            Log.w(TAG, "Not support advanced Vpn");
            finish();
            return;
        }
        String callingPackage = getCallingPackage();
        if (TextUtils.equals(WILDLIFE_PACKAGE_NAME, callingPackage)) {
            if (AppBypassSharedPreferenceUtils.isFirstTimeSetBypassToggle(this)) {
                AppBypassSharedPreferenceUtils.setupFirstTimeSetBypassToggle(this, false);
            }
        } else if (callingPackage != null) {
            throw new SecurityException("Illegal caller: " + callingPackage);
        }
        AppBypassUtils.removeUninstalledApp(this);
        mViewModel = new ViewModelProvider(this).get(AppBypassViewModel.class);
        if (SettingsThemeHelper.isExpressiveTheme(this)) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            com.android.settingslib.collapsingtoolbar.R.id.content_frame,
                            new AppBypassFragment(),
                            TAG)
                    .commit();
            return;
        }
        setContentView(R.layout.vpn_app_bypass_activity);
        mEnabledAdapter = new AppBypassEnabledAdapter(this, this);
        mCandidateAdapter = new AppBypassCandidateAdapter(this, this);
        mCarrierAppBypassSwitch = requireViewById(R.id.carrier_app_bypass_toggle);
        mCarrierAppsSuggestionChip = requireViewById(R.id.carrier_apps_suggestion_chip);
    }

    @Override
    protected void onStart() {
        super.onStart();
        observeDataFromViewModel();
        if (!SettingsThemeHelper.isExpressiveTheme(this)) {
            initEnabledAdapter();
            initCandidateAdapter();
            initCarrierAppView();
        }
        mViewModel.fillAppBypassLists();
        if (shouldShowCarrierAppBypassBottomSheet()) {
            launchCarrierAppBypassBottomSheet(false);
        }
    }

    private boolean shouldShowCarrierAppBypassBottomSheet() {
        return !mIsShowBottomSheet
                && getIntent()
                        .getBooleanExtra(AppBypassNotifier.EXTRA_SHOW_BYPASS_SUGGESTION, false)
                && !AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(this).isEmpty();
    }

    @Override
    public void finish() {
        if (mIsAdvancedVpnSupported) {
            sendResult();
        }
        super.finish();
    }

    private void handleCarrierAppToggle() {
        if (mCarrierAppBypassSwitch.isChecked()) {
            mCarrierAppBypassSwitch.setChecked(false);
            resetCarrierAppsSuggestion();
            AppBypassSharedPreferenceUtils.setIgnoreVpnForCarrierApp(this, false);
            ImmutableList<String> carrierApps =
                    AppBypassSharedPreferenceUtils.getCarrierAppList(this);
            if (carrierApps.isEmpty()) {
                Log.w(TAG, "Carrier App list is empty");
                return;
            }
            mViewModel.removeAppListFromBypassList(carrierApps);
            return;
        }
        launchCarrierAppBypassBottomSheet(true);
    }

    void handleCarrierAppToggleFromFragment(boolean isChecked) {
        if (isChecked) {
            launchCarrierAppBypassBottomSheet(true);
            return;
        }
        resetCarrierAppsSuggestion();
        AppBypassSharedPreferenceUtils.setIgnoreVpnForCarrierApp(this, false);
        ImmutableList<String> carrierApps = AppBypassSharedPreferenceUtils.getCarrierAppList(this);
        if (carrierApps.isEmpty()) {
            Log.w(TAG, "Carrier App list is empty");
            return;
        }
        mViewModel.removeAppListFromBypassList(carrierApps);
    }

    private void initCarrierAppView() {
        mCarrierAppBypassSwitch.setChecked(
                AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(this));
        mCarrierAppBypassSwitch.setClickable(false);
        mCarrierAppBypassSwitch.setOnTouchListener((view, event) -> {
            if (mCarrierAppBypassSwitch == view && event.getAction() == MotionEvent.ACTION_UP) {
                handleCarrierAppToggle();
            }
            return true;
        });
        ImmutableList<String> suggestedApps =
                AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(this);
        mCarrierAppsSuggestionChip.setVisibility(
                suggestedApps.isEmpty() ? View.GONE : View.VISIBLE);
        mCarrierAppsSuggestionChip.setOnClickListener(
                v -> launchCarrierAppBypassBottomSheet(false));
        requireViewById(R.id.carrier_app_bypass_layout)
                .setOnClickListener(v -> handleCarrierAppToggle());
    }

    void launchCarrierAppBypassBottomSheetFromFragment(boolean initializeAll) {
        launchCarrierAppBypassBottomSheet(initializeAll);
    }

    private void sendResult() {
        List<String> enabledList = mViewModel.getAppBypassEnabledLiveData().getValue();
        setResult(
                RESULT_OK,
                new Intent()
                        .putExtra(APP_BYPASS_COUNT, enabledList.size())
                        .putExtra(
                                EXTRA_IGNORE_VPN_FOR_CARRIER_APPS,
                                AppBypassSharedPreferenceUtils.isIgnoreVpnForCarrierApp(this))
                        .putStringArrayListExtra(
                                EXTRA_APP_BYPASS_LIST, new ArrayList<>(enabledList)));
    }

    @Override
    public void onItemClick(String packageName, Action action) {
        if (action.equals(Action.ADD)) {
            if (!SettingsThemeHelper.isExpressiveTheme(this)) {
                requireViewById(R.id.candidate_apps_header_text)
                        .sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
            }
            mViewModel.addAppToBypassList(packageName);
        } else if (action.equals(Action.REMOVE)) {
            if (!SettingsThemeHelper.isExpressiveTheme(this)) {
                requireViewById(R.id.enabled_apps_header_text)
                        .sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
            }
            mViewModel.removeAppFromBypassList(packageName);
        }
    }

    private void observeDataFromViewModel() {
        Verify.verify(mViewModel != null);
        if (!SettingsThemeHelper.isExpressiveTheme(this)) {
            mViewModel.getAppBypassCandidateLiveData().observe(this, this::updateAppCandidateList);
            mViewModel.getAppBypassEnabledLiveData().observe(this, this::updateAppEnabledList);
        }
        mViewModel
                .getSetAppBypassEnabledLiveData()
                .observe(this, this::onSetAppBypassEnabledFinished);
    }

    @VisibleForTesting
    void updateAppEnabledList(List<String> enabledList) {
        TextView hintText = requireViewById(R.id.enabled_apps_hint_text);
        RecyclerView recyclerView = requireViewById(R.id.enabled_apps_list);
        if (enabledList.isEmpty()) {
            hintText.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            hintText.setVisibility(View.GONE);
            mEnabledAdapter.updateDataList(enabledList);
            mEnabledAdapter.notifyDataSetChanged();
        }
    }

    @VisibleForTesting
    void updateAppCandidateList(List<String> candidateList) {
        mCandidateAdapter.updateDataList(candidateList);
        mCandidateAdapter.notifyDataSetChanged();
    }

    @VisibleForTesting
    void onSetAppBypassEnabledFinished(boolean success) {
        if (!success) {
            Log.d(TAG, "onSetAppBypassEnabledFinished: result is false.");
        } else {
            mViewModel.fillAppBypassLists();
        }
    }

    private void initEnabledAdapter() {
        RecyclerView recyclerView = requireViewById(R.id.enabled_apps_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(mEnabledAdapter);
    }

    private void initCandidateAdapter() {
        RecyclerView recyclerView = requireViewById(R.id.candidate_apps_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(mCandidateAdapter);
    }

    private void launchCarrierAppBypassBottomSheet(boolean initializeAll) {
        if (mIsShowBottomSheet) {
            return;
        }
        ArrayList<String> carrierApps = new ArrayList<>();
        if (initializeAll) {
            carrierApps.addAll(AppBypassSharedPreferenceUtils.getCarrierAppList(this));
        } else {
            carrierApps.addAll(AppBypassSharedPreferenceUtils.getSuggestedCarrierAppList(this));
        }
        ArrayList<String> installedCarrierApps =
                new ArrayList<>(
                        carrierApps.stream()
                                .filter(pkg -> PackageUtils.isExistApp(this, pkg))
                                .collect(Collectors.toList()));
        Intent intent =
                new Intent(this, CarrierAppsBottomSheetActivity.class)
                        .putStringArrayListExtra(
                                CarrierAppsBottomSheetActivity.EXTRA_CARRIER_APP_LIST,
                                installedCarrierApps)
                        .putExtra(
                                CarrierAppsBottomSheetActivity.EXTRA_INITIALIZE_ALL_CARRIER_APPS,
                                initializeAll);
        mIsShowBottomSheet = true;
        startActivityForResult(intent, REQUEST_CODE_CARRIER_APPS_BOTTOM_SHEET);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_CARRIER_APPS_BOTTOM_SHEET) {
            mIsShowBottomSheet = false;
            if (resultCode == RESULT_OK) {
                AppBypassSharedPreferenceUtils.setIgnoreVpnForCarrierApp(this, true);
                if (SettingsThemeHelper.isExpressiveTheme(this)) {
                    updateFragmentCarrierAppView();
                } else {
                    mCarrierAppBypassSwitch.setChecked(true);
                    resetCarrierAppsSuggestion();
                }
                ArrayList<String> selectedApps =
                        data.getStringArrayListExtra(
                                CarrierAppsBottomSheetActivity.EXTRA_CARRIER_APP_LIST);
                if (selectedApps == null || selectedApps.isEmpty()) {
                    return;
                }
                mViewModel.addAppListToBypassList(selectedApps);
            }
        }
    }

    private void resetCarrierAppsSuggestion() {
        AppBypassSharedPreferenceUtils.setSuggestedBypassList(this, new ArrayList<>());
        if (SettingsThemeHelper.isExpressiveTheme(this)) {
            updateFragmentCarrierAppView();
            return;
        }
        mCarrierAppsSuggestionChip.setVisibility(View.GONE);
    }

    private void updateFragmentCarrierAppView() {
        AppBypassFragment fragment =
                (AppBypassFragment) getSupportFragmentManager().findFragmentByTag(TAG);
        if (fragment != null) {
            fragment.updateCarrierAppView();
        }
    }
}
