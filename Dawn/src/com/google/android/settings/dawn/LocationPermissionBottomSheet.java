/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.text.SpannableString;
import android.text.style.UnderlineSpan;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.WindowManagerPolicyConstants;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.settingslib.HelpUtils;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class LocationPermissionBottomSheet extends BottomSheetDialogFragment {
    private static final String TAG = "LocationPermissionBottomSheet";
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";
    private static final float VERTICAL_BUTTON_SPACING_DP = 16.0f;

    private Context mContext;
    int mTopInset = 0;
    int mBottomInset = 0;
    int mLeftInset = 0;
    int mRightInset = 0;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        mContext = context;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public int getTheme() {
        return R.style.Theme_M3_BottomSheet;
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        ContextThemeWrapper themedContext = createThemedContext();
        BottomSheetDialog dialog = new BottomSheetDialog(themedContext, getTheme());
        dialog.setContentView(
                LayoutInflater.from(themedContext)
                        .inflate(R.layout.onboarding_location_permission_bottom_sheet, null));
        dialog.setOnShowListener(dialogInterface -> {
            View bottomSheet =
                    ((BottomSheetDialog) dialogInterface)
                            .findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                Drawable background =
                        ContextCompat.getDrawable(
                                requireContext(), R.drawable.rounded_top_corners_background);
                if (background != null) {
                    bottomSheet.setBackground(background);
                }
            }
            ViewCompat.setOnApplyWindowInsetsListener(bottomSheet, this::onApplyInsets);
            ViewCompat.requestApplyInsets(bottomSheet);
        });
        return dialog;
    }

    private WindowInsetsCompat onApplyInsets(View view, WindowInsetsCompat windowInsets) {
        Log.d(TAG, "setOnApplyWindowInsetsListener");
        Insets insets =
                windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                                | WindowInsetsCompat.Type.displayCutout());
        mBottomInset = insets.bottom;
        mTopInset = insets.top;
        mLeftInset = insets.left;
        mRightInset = insets.right;
        if (view instanceof ViewGroup viewGroup && viewGroup.getChildCount() > 0) {
            updateBottomSheetLayout(viewGroup.getChildAt(0));
        }
        return windowInsets;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Dialog dialog = getDialog();
        if (dialog == null) {
            return;
        }
        View content =
                LayoutInflater.from(createThemedContext())
                        .inflate(R.layout.onboarding_location_permission_bottom_sheet, null);
        dialog.setContentView(content);
        ViewCompat.requestApplyInsets(content);
    }

    private ContextThemeWrapper createThemedContext() {
        return new ContextThemeWrapper(
                requireContext(),
                com.google.android.material.R.style.Theme_Material3_DayNight_NoActionBar);
    }

    void configureBottomSheetWidth(FrameLayout bottomSheet) {
        if (!(bottomSheet.getLayoutParams() instanceof CoordinatorLayout.LayoutParams params)) {
            return;
        }
        boolean isLandscape =
                getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE;
        Log.d(TAG, "isLandscape: " + isLandscape);
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        if (!isLandscape) {
            params.leftMargin = 0;
            params.rightMargin = 0;
        } else if (isGestureNavigationEnabled()) {
            int inset = Math.max(mLeftInset, mRightInset);
            params.leftMargin = inset;
            params.rightMargin = inset;
            Log.d(TAG, "Landscape (Gesture): Applied symmetric inset: " + inset);
        } else {
            WindowInsets rootInsets = bottomSheet.getRootWindowInsets();
            android.graphics.Insets navBarInsets =
                    rootInsets != null
                            ? rootInsets.getInsets(WindowInsets.Type.navigationBars())
                            : android.graphics.Insets.NONE;
            int navBarWidth = Math.max(navBarInsets.left, navBarInsets.right);
            if (navBarInsets.right > 0) {
                params.leftMargin = mLeftInset;
                params.rightMargin = mLeftInset + navBarWidth;
            } else if (navBarInsets.left > 0) {
                params.rightMargin = mRightInset;
                params.leftMargin = mRightInset + navBarWidth;
            } else {
                int inset = Math.max(mLeftInset, mRightInset);
                params.leftMargin = inset;
                params.rightMargin = inset;
                Log.d(TAG, "No side bar detected. symmetric inset: " + inset);
            }
            Log.d(TAG, "Final Margins L=" + params.leftMargin + " R=" + params.rightMargin);
        }
        params.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        bottomSheet.setLayoutParams(params);
        bottomSheet.requestLayout();
    }

    void updateBottomSheetLayout(View content) {
        Log.d(TAG, "updateBottomSheetLayout");
        if (content == null) {
            return;
        }
        Dialog dialog = getDialog();
        if (dialog == null) {
            return;
        }
        FrameLayout bottomSheet =
                dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottomSheet == null) {
            return;
        }
        configureBottomSheetWidth(bottomSheet);
        BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
        if (content instanceof ViewGroup viewGroup) {
            viewGroup.setClipToPadding(true);
            viewGroup.setClipChildren(true);
            viewGroup.setPadding(
                    viewGroup.getPaddingLeft(),
                    viewGroup.getPaddingTop(),
                    viewGroup.getPaddingRight(),
                    mBottomInset);
        }
        Runnable layoutRunnable = () -> layOutBottomSheet(content, bottomSheet, behavior);
        if (content.isLaidOut() && content.getMeasuredHeight() > 0) {
            Log.d(TAG, "updateBottomSheetLayout, isLaidOut");
            layoutRunnable.run();
            return;
        }
        content.getViewTreeObserver()
                .addOnGlobalLayoutListener(
                        new ViewTreeObserver.OnGlobalLayoutListener() {
                            @Override
                            public void onGlobalLayout() {
                                if (content == null || !content.getViewTreeObserver().isAlive()) {
                                    return;
                                }
                                content.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                layoutRunnable.run();
                            }
                        });
    }

    private void layOutBottomSheet(
            View content, FrameLayout bottomSheet, BottomSheetBehavior<FrameLayout> behavior) {
        initContent(content);
        content.measure(
                View.MeasureSpec.makeMeasureSpec(bottomSheet.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int measuredHeight = content.getMeasuredHeight();
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        boolean shouldUseFullScreen = mTopInset + measuredHeight >= screenHeight;
        Log.d(TAG, "updateBottomSheetLayout, Screen Height: " + screenHeight);
        Log.d(TAG, "updateBottomSheetLayout, Measured Height(+Padding): " + measuredHeight);
        Log.d(TAG, "updateBottomSheetLayout, shouldUseFullScreen: " + shouldUseFullScreen);
        if (shouldUseFullScreen) {
            if (bottomSheet.getLayoutParams() != null) {
                bottomSheet.getLayoutParams().height = screenHeight;
            }
            behavior.setPeekHeight(screenHeight);
        } else {
            if (bottomSheet.getLayoutParams() != null) {
                bottomSheet.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
            behavior.setPeekHeight(measuredHeight);
        }
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void launchMapsPermissionScreen() {
        Log.d(TAG, "launchMapsPermissionScreen");
        startActivity(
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
        dismiss();
    }

    private void openLearnMorePage() {
        Intent intent = new Intent();
        intent.setAction(Intent.ACTION_VIEW);
        intent.setData(
                HelpUtils.uriWithAddedParameters(
                        requireContext(),
                        Uri.parse(getString(R.string.learn_more_url_location_permission))));
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    private boolean isGestureNavigationEnabled() {
        return WindowManagerPolicyConstants.NAV_BAR_MODE_GESTURAL
                == requireContext()
                        .getResources()
                        .getInteger(com.android.internal.R.integer.config_navBarInteractionMode);
    }

    void initContent(View content) {
        LinearLayout buttonContainer = content.findViewById(R.id.buttonContainer);
        Button noThanksButton = content.findViewById(R.id.btnNoThanks);
        Button updatePermissionsButton = content.findViewById(R.id.btnUpdatePermissions);
        TextView learnMore = content.findViewById(R.id.tvLearnMore);
        int unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        noThanksButton.measure(unspecified, unspecified);
        updatePermissionsButton.measure(unspecified, unspecified);
        float density = getResources().getDisplayMetrics().density;
        int totalAvailableWidth = buttonContainer.getWidth();
        int noThanksButtonWidth = noThanksButton.getMeasuredWidth();
        int updatePermissionsButtonWidth = updatePermissionsButton.getMeasuredWidth();
        Log.d(TAG, "totalAvailableWidth (Container): " + totalAvailableWidth);
        Log.d(TAG, "noThanksButtonWidth (Actual): " + noThanksButtonWidth);
        Log.d(TAG, "updatePermissionsButtonWidth (Actual): " + updatePermissionsButtonWidth);
        int combinedRequiredWidth = noThanksButtonWidth + updatePermissionsButtonWidth;
        Log.d(TAG, "combinedRequiredWidth: " + combinedRequiredWidth);
        if (combinedRequiredWidth >= totalAvailableWidth) {
            Log.d(TAG, "Switching to vertical layout.");
            buttonContainer.removeAllViews();
            buttonContainer.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams topParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            topParams.bottomMargin = (int) (density * VERTICAL_BUTTON_SPACING_DP);
            buttonContainer.addView(updatePermissionsButton, topParams);
            buttonContainer.addView(
                    noThanksButton,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            Log.d(TAG, "Keeping horizontal layout.");
            buttonContainer.removeAllViews();
            buttonContainer.setOrientation(LinearLayout.HORIZONTAL);
            buttonContainer.addView(
                    noThanksButton,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
            buttonContainer.addView(
                    new Space(buttonContainer.getContext()),
                    new LinearLayout.LayoutParams(0, 0, 1.0f));
            buttonContainer.addView(
                    updatePermissionsButton,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        noThanksButton.setOnClickListener(v -> dismiss());
        updatePermissionsButton.setOnClickListener(v -> launchMapsPermissionScreen());
        SpannableString learnMoreText = new SpannableString(learnMore.getText());
        learnMoreText.setSpan(new UnderlineSpan(), 0, learnMoreText.length(), 0);
        learnMore.setText(learnMoreText);
        learnMore.setOnClickListener(v -> openLearnMorePage());
    }
}
