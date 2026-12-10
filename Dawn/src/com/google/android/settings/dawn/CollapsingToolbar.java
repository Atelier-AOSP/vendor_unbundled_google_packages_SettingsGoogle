/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.graphics.text.LineBreakConfig;
import android.text.Layout;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toolbar;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;

public class CollapsingToolbar extends FrameLayout {
    private static final String TAG = "CollapsingToolbar";
    private static final float TOOLBAR_LINE_SPACING_MULTIPLIER = 1.1f;

    private AppBarLayout mAppBarLayout;
    private CollapsingToolbarLayout mCollapsingToolbarLayout;
    private View mContentContainer;
    private FrameLayout mContentFrameLayout;
    private View mContentSpacer;
    private View mProgressIndicator;
    private Toolbar mToolbar;

    public CollapsingToolbar(Context context) {
        this(context, null);
    }

    public CollapsingToolbar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CollapsingToolbar(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public CollapsingToolbar(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        addView(
                onCreateView(
                        LayoutInflater.from(context), null, R.layout.collapsing_toolbar_expressive),
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View onCreateView(LayoutInflater inflater, ViewGroup parent, int layoutResId) {
        Log.w(TAG, "onCreateView");
        View view = inflater.inflate(layoutResId, parent, false);
        mCollapsingToolbarLayout = view.findViewById(R.id.collapsing_toolbar);
        mAppBarLayout = view.findViewById(R.id.app_bar);
        mContentFrameLayout = view.findViewById(R.id.content_frame);
        mToolbar = view.findViewById(R.id.action_bar);
        mContentContainer = view.findViewById(R.id.content_container);
        mContentSpacer = view.findViewById(R.id.content_spacer);
        mProgressIndicator = view.findViewById(R.id.progress_indicator);
        mCollapsingToolbarLayout.setLineSpacingMultiplier(TOOLBAR_LINE_SPACING_MULTIPLIER);
        mCollapsingToolbarLayout.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL_FAST);
        mCollapsingToolbarLayout.setStaticLayoutBuilderConfigurer(builder ->
                builder.setLineBreakConfig(
                        new LineBreakConfig.Builder()
                                .setLineBreakWordStyle(LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE)
                                .build()));
        return view;
    }

    public FrameLayout getContentFrameLayout() {
        return mContentFrameLayout;
    }

    public Toolbar getToolbar() {
        return mToolbar;
    }

    public AppBarLayout getAppBarLayout() {
        return mAppBarLayout;
    }

    public boolean isScrollEnabled() {
        return (((AppBarLayout.LayoutParams) mCollapsingToolbarLayout.getLayoutParams())
                                .getScrollFlags()
                        & AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL)
                != 0;
    }

    public int getContentContainerHeight() {
        return mContentContainer.getHeight();
    }

    public void setProgressVisible(boolean visible) {
        Log.d(
                TAG,
                "setProgressVisible: "
                        + visible
                        + ", mProgressIndicator is null: "
                        + (mProgressIndicator == null));
        if (mProgressIndicator != null) {
            mProgressIndicator.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }
}
