/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.app.ActionBar;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.UserInfo;
import android.graphics.Insets;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.os.UserManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toolbar;

import androidx.core.view.MenuProvider;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import com.google.android.material.appbar.AppBarLayout;

public abstract class CollapsingToolbarFooterBaseFragment extends SettingsBasePreferenceFragment {
    private static final String TAG = "CollapsingToolbarFooterBaseFragment";
    private static final long NO_NETWORK_DIALOG_DELAY_MS = 1000L;
    private static final int MENU_ID_CANCEL = 1;

    private float mAppBarScrollPercentage;
    private Button mButton;
    private Button mButtonDynamic;
    private CollapsingToolbar mCollapsingToolbar;
    private ConnectivityManager mConnectivityManager;
    private View mFooterDivider;
    private View mFooterFrame;
    private MenuProvider mMenuProvider;
    private MetricsFeatureProvider mMetricsFeatureProvider;
    private ConnectivityManager.NetworkCallback mNetworkCallback;
    private AlertDialog mNoNetworkDialog;
    private Runnable mShowNoNetworkDialogRunnable;
    private boolean mIsLogicEnabled = false;
    private boolean mIsNetworkValidated = false;
    private final Handler mNetworkHandler = new Handler(Looper.getMainLooper());

    private final RecyclerView.OnScrollListener mOnScrollListener =
            new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                    updateFooterScrollIndicator();
                }

                @Override
                public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                    updateFooterScrollIndicator();
                }
            };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mConnectivityManager =
                (ConnectivityManager)
                        requireActivity().getSystemService(Context.CONNECTIVITY_SERVICE);
        mMetricsFeatureProvider = FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
        mShowNoNetworkDialogRunnable =
                () -> {
                    Log.d(TAG, "onLost runnable: No network restored. Showing dialog.");
                    if (getActivity() == null || getActivity().isFinishing()) {
                        return;
                    }
                    if (mIsNetworkValidated) {
                        showNoDataNetworkDialog();
                        onNetworkAvailable(false);
                    }
                    mIsNetworkValidated = false;
                };
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view =
                inflater.inflate(R.layout.collapsing_toolbar_footer_base_layout, container, false);
        mCollapsingToolbar = view.findViewById(R.id.onboarding_collapsing_toolbar);
        mFooterDivider = view.findViewById(R.id.footer_divider);
        mFooterFrame = view.findViewById(R.id.footer_frame);
        if (OnboardingUtils.isUiRefreshV2Enabled(requireContext())) {
            mFooterDivider.setVisibility(View.GONE);
        }
        mButton = view.findViewById(R.id.button_always_on);
        mButtonDynamic = view.findViewById(R.id.button_dynamic);
        setActionBar(mCollapsingToolbar);
        mCollapsingToolbar
                .getAppBarLayout()
                .setExpanded(OnboardingUtils.isUiRefreshV2Enabled(requireContext()), false);
        FrameLayout contentFrameLayout = mCollapsingToolbar.getContentFrameLayout();
        contentFrameLayout.addView(
                super.onCreateView(inflater, contentFrameLayout, savedInstanceState),
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        getListView().addOnScrollListener(mOnScrollListener);
        getListView().setVerticalScrollBarEnabled(false);
        mCollapsingToolbar
                .getAppBarLayout()
                .addOnOffsetChangedListener(this::onAppBarOffsetChanged);
        mCollapsingToolbar.setTouchscreenBlocksFocus(false);
        mCollapsingToolbar.getAppBarLayout().setTouchscreenBlocksFocus(false);
        Toolbar toolbar = view.findViewById(com.android.settings.R.id.action_bar);
        if (toolbar != null) {
            toolbar.setTouchscreenBlocksFocus(false);
        }
        container.setOnApplyWindowInsetsListener((v, windowInsets) -> {
            Insets insets =
                    windowInsets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            ViewGroup.MarginLayoutParams containerParams =
                    (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            containerParams.setMargins(insets.left, insets.top, insets.right, 0);
            v.setLayoutParams(containerParams);
            // The refreshed all-set page moves the dynamic button to the bottom.
            Button bottomButton =
                    this instanceof OnboardingAllSetFragment
                                    && OnboardingUtils.isUiRefreshV2Enabled(v.getContext())
                            ? mButtonDynamic
                            : mButton;
            ViewGroup.MarginLayoutParams buttonParams =
                    (ViewGroup.MarginLayoutParams) bottomButton.getLayoutParams();
            buttonParams.bottomMargin = insets.bottom;
            bottomButton.setLayoutParams(buttonParams);
            return new WindowInsets.Builder(windowInsets)
                    .setInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout(),
                            Insets.of(0, 0, 0, 0))
                    .build();
        });
        return view;
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (mIsLogicEnabled) {
            checkInitialNetworkStatus();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mIsLogicEnabled) {
            startListeningForNetworkChanges();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mIsLogicEnabled) {
            stopListeningForNetworkChanges();
            mNetworkHandler.removeCallbacks(mShowNoNetworkDialogRunnable);
        }
    }

    protected void onNetworkAvailable(boolean available) {
        Log.d(TAG, "onNetworkAvailable");
    }

    protected void onNetworkRestored() {
        Log.d(TAG, "onNetworkRestored");
    }

    protected void enableStatusNetworkLogic() {
        mIsLogicEnabled = true;
    }

    private void checkInitialNetworkStatus() {
        Network activeNetwork = mConnectivityManager.getActiveNetwork();
        if (activeNetwork == null) {
            Log.d(TAG, "checkInitialNetworkStatus, No active network");
            showNoDataNetworkDialog();
            onNetworkAvailable(false);
            mIsNetworkValidated = false;
            return;
        }
        NetworkCapabilities capabilities =
                mConnectivityManager.getNetworkCapabilities(activeNetwork);
        if (capabilities == null
                || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            showNoDataNetworkDialog();
            onNetworkAvailable(false);
            mIsNetworkValidated = false;
        } else {
            onNetworkAvailable(true);
            mIsNetworkValidated = true;
        }
    }

    private void startListeningForNetworkChanges() {
        if (mNetworkCallback != null) {
            Log.d(TAG, "The network monitor is already running. No need to restart it again.");
            return;
        }
        Log.d(TAG, "Start monitoring network status changes.");
        mNetworkCallback =
                new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onLost(Network network) {
                        Log.d(
                                TAG,
                                "onLost: Default network "
                                        + network
                                        + " lost. Scheduling dialog check in 1000ms. Current"
                                        + " mIsNetworkValidated: "
                                        + mIsNetworkValidated);
                        mNetworkHandler.postDelayed(
                                mShowNoNetworkDialogRunnable, NO_NETWORK_DIALOG_DELAY_MS);
                    }

                    @Override
                    public void onCapabilitiesChanged(
                            Network network, NetworkCapabilities capabilities) {
                        super.onCapabilitiesChanged(network, capabilities);
                        boolean isValidated =
                                capabilities.hasCapability(
                                        NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                        boolean isCaptivePortal =
                                capabilities.hasCapability(
                                        NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
                        Log.d(
                                TAG,
                                "onCapabilitiesChanged: network="
                                        + network
                                        + ", isValidated="
                                        + isValidated
                                        + ", oldState="
                                        + mIsNetworkValidated);
                        mNetworkHandler.removeCallbacks(mShowNoNetworkDialogRunnable);
                        if (isValidated) {
                            if (!mIsNetworkValidated) {
                                Log.d(
                                        TAG,
                                        "onCapabilitiesChanged: Network has been restored and"
                                                + " validated!");
                                if (getActivity() != null) {
                                    getActivity()
                                            .runOnUiThread(() -> {
                                                onNetworkRestored();
                                                onNetworkAvailable(true);
                                                if (mNoNetworkDialog != null
                                                        && mNoNetworkDialog.isShowing()) {
                                                    mNoNetworkDialog.dismiss();
                                                }
                                            });
                                }
                            }
                            mIsNetworkValidated = true;
                            return;
                        }
                        if (mIsNetworkValidated) {
                            Log.d(TAG, "onCapabilitiesChanged: Network lost validation.");
                            if (isCaptivePortal) {
                                Log.d(TAG, "onCapabilitiesChanged: it's a Captive Portal.");
                            }
                            if (getActivity() != null) {
                                getActivity()
                                        .runOnUiThread(() -> {
                                            showNoDataNetworkDialog();
                                            onNetworkAvailable(false);
                                        });
                            }
                        }
                        mIsNetworkValidated = false;
                    }
                };
        mConnectivityManager.registerDefaultNetworkCallback(mNetworkCallback);
    }

    private void stopListeningForNetworkChanges() {
        if (mNetworkCallback == null) {
            return;
        }
        Log.d(TAG, "Stop listening for network status changes");
        try {
            mConnectivityManager.unregisterNetworkCallback(mNetworkCallback);
        } catch (Exception e) {
            Log.e(TAG, "Erro when stop listening for network status changes", e);
        }
        mNetworkCallback = null;
    }

    private void showNoDataNetworkDialog() {
        Log.d(TAG, "showNoDataNetworkDialog");
        mNoNetworkDialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.onboarding_no_data_network_dialog_title)
                        .setMessage(R.string.onboarding_no_data_network_dialog_message)
                        .setPositiveButton(
                                R.string.onboarding_no_data_network_dialog_positive, null)
                        .setOnDismissListener(
                                dialog -> Log.d(TAG, "Dialog dismiss, keeps monitoring"))
                        .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mNetworkHandler.removeCallbacks(mShowNoNetworkDialogRunnable);
        if (mNoNetworkDialog != null && mNoNetworkDialog.isShowing()) {
            mNoNetworkDialog.dismiss();
        }
    }

    public Button getFooterButton() {
        return mButton;
    }

    public Button getFooterButtonDynamic() {
        return mButtonDynamic;
    }

    public void setProgressVisible(boolean visible) {
        if (mCollapsingToolbar != null) {
            mCollapsingToolbar.setProgressVisible(visible);
        }
    }

    public void setFooterVisible(boolean visible) {
        if (mFooterFrame != null) {
            mFooterFrame.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    MetricsFeatureProvider getMetricsFeatureProvider() {
        return mMetricsFeatureProvider;
    }

    public boolean isWorkProfile() {
        int userId = UserHandle.myUserId();
        UserInfo info = UserManager.get(requireContext()).getUserInfo(userId);
        if (info == null) {
            Log.w(TAG, "info is null");
            return false;
        }
        Log.d(TAG, "user id: " + userId + ", info.isFull: " + info.isFull());
        return !info.isFull();
    }

    void addMenu() {
        FragmentActivity activity = requireActivity();
        if (activity == null || mMenuProvider != null) {
            return;
        }
        mMenuProvider =
                new MenuProvider() {
                    @Override
                    public void onCreateMenu(Menu menu, MenuInflater menuInflater) {
                        MenuItem item =
                                menu.add(
                                        Menu.NONE,
                                        MENU_ID_CANCEL,
                                        Menu.NONE,
                                        android.R.string.cancel);
                        item.setActionView(R.layout.onboarding_menu_cancel);
                        item.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
                        View actionView = item.getActionView();
                        if (actionView != null) {
                            actionView.setOnClickListener(v -> showExitOnboardingDialog());
                        }
                    }

                    @Override
                    public boolean onMenuItemSelected(MenuItem item) {
                        if (item.getItemId() != MENU_ID_CANCEL) {
                            return false;
                        }
                        showExitOnboardingDialog();
                        return true;
                    }
                };
        activity.addMenuProvider(mMenuProvider);
    }

    void removeMenu() {
        FragmentActivity activity = requireActivity();
        if (activity == null || mMenuProvider == null) {
            return;
        }
        activity.removeMenuProvider(mMenuProvider);
        mMenuProvider = null;
    }

    private void showExitOnboardingDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.onboarding_exit_confirmation_dialog_title)
                .setMessage(R.string.onboarding_exit_confirmation_dialog_message)
                .setPositiveButton(
                        R.string.onboarding_exit_confirmation_dialog_positive,
                        (dialog, which) -> {
                            FragmentActivity activity = getActivity();
                            if (activity != null && !activity.isFinishing()) {
                                activity.finish();
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void setActionBar(CollapsingToolbar collapsingToolbar) {
        requireActivity().setActionBar(collapsingToolbar.getToolbar());
        ActionBar actionBar = requireActivity().getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setHomeButtonEnabled(true);
            actionBar.setDisplayShowTitleEnabled(true);
            actionBar.setHomeAsUpIndicator(
                    com.android.settingslib.collapsingtoolbar.R.drawable
                            .settingslib_expressive_icon_back);
        }
    }

    private void onAppBarOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
        mAppBarScrollPercentage =
                (float) (appBarLayout.getTotalScrollRange() + verticalOffset)
                        / appBarLayout.getTotalScrollRange();
        updateFooterScrollIndicator();
    }

    private void updateFooterScrollIndicator() {
        if (!mCollapsingToolbar.isScrollEnabled()) {
            return;
        }
        if (mAppBarScrollPercentage == 1.0f
                && mCollapsingToolbar.getAppBarLayout().getHeight()
                                + mCollapsingToolbar.getContentContainerHeight()
                        < mCollapsingToolbar.getHeight()) {
            mFooterDivider.setBackground(null);
            return;
        }
        if (mAppBarScrollPercentage != 0.0f) {
            mFooterDivider.setBackgroundResource(
                    com.android.internal.R.drawable.scroll_indicator_material);
            return;
        }
        if (getListScrollPercentage() == 1.0f) {
            mFooterDivider.setBackground(null);
        } else {
            mFooterDivider.setBackgroundResource(
                    com.android.internal.R.drawable.scroll_indicator_material);
        }
    }

    private float getListScrollPercentage() {
        int extent = getListView().computeVerticalScrollExtent();
        int range = getListView().computeVerticalScrollRange();
        if (range <= extent) {
            return 1.0f;
        }
        return (getListView().computeVerticalScrollOffset() * 1.0f) / (range - extent);
    }
}
