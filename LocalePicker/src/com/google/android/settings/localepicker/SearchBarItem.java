/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.localepicker;

import android.content.Context;
import android.content.res.TypedArray;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.setupdesign.R;
import com.google.android.setupdesign.items.AbstractItem;
import com.google.android.setupdesign.util.ItemStyler;
import com.google.android.setupdesign.util.LayoutStyler;
import com.google.android.setupdesign.util.ThemeHelper;

public class SearchBarItem extends AbstractItem {
    private boolean mEnabled;
    private TextWatcher mInternalTextWatcher;
    private boolean mIsInlineSearchEnabled;
    private boolean mIsSearchingState;
    private int mLayoutRes;
    private String mQuery;
    private boolean mShouldApplyGlifExpressiveStyle;
    private TextWatcher mTextWatcher;
    private boolean mVisible;

    @Override
    public boolean isGroupDivider() {
        return true;
    }

    private int dpToPx(Context context, int dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density);
    }

    public void setInlineSearchListener(TextWatcher textWatcher) {
        mTextWatcher = textWatcher;
        notifyItemChanged();
    }

    void setInlineSearchEnabled(boolean enabled) {
        mIsInlineSearchEnabled = enabled;
    }

    public void setSearchingState(boolean isSearching) {
        if (mIsSearchingState == isSearching) {
            return;
        }
        mIsSearchingState = isSearching;
        notifyItemChanged();
    }

    public SearchBarItem() {
        mEnabled = true;
        mVisible = true;
        mQuery = "";
        mIsSearchingState = false;
        mIsInlineSearchEnabled = false;
        mLayoutRes = getDefaultLayoutResource();
    }

    public SearchBarItem(Context context, AttributeSet attrs) {
        super(context, attrs);
        mEnabled = true;
        mVisible = true;
        mQuery = "";
        mIsSearchingState = false;
        mShouldApplyGlifExpressiveStyle = ThemeHelper.shouldApplyGlifExpressiveStyle(context);
        mIsInlineSearchEnabled =
                SetupLocalePickerListController.isInlineLocaleSearchEnabled(context);
        TypedArray styledAttrs = context.obtainStyledAttributes(attrs, R.styleable.SudItem);
        mEnabled = styledAttrs.getBoolean(R.styleable.SudItem_android_enabled, true);
        mLayoutRes =
                styledAttrs.getResourceId(
                        R.styleable.SudItem_android_layout, getDefaultLayoutResource());
        mVisible = styledAttrs.getBoolean(R.styleable.SudItem_android_visible, true);
        styledAttrs.recycle();
    }

    protected int getDefaultLayoutResource() {
        if (mIsInlineSearchEnabled) {
            if (mShouldApplyGlifExpressiveStyle) {
                return com.google.android.settings.localepicker.R.layout
                        .desktop_search_bar_expressive_item;
            }
            return com.google.android.settings.localepicker.R.layout.desktop_search_bar_item;
        }
        if (mShouldApplyGlifExpressiveStyle) {
            return com.google.android.settings.localepicker.R.layout.search_bar_expressive_item;
        }
        return com.google.android.settings.localepicker.R.layout.search_bar_item;
    }

    @Override
    public int getCount() {
        return isVisible() ? 1 : 0;
    }

    @Override
    public boolean isEnabled() {
        return mEnabled;
    }

    @Override
    public int getLayoutResource() {
        return mLayoutRes;
    }

    public void setVisible(boolean visible) {
        if (mVisible == visible) {
            return;
        }
        mVisible = visible;
        if (!visible) {
            notifyItemRangeRemoved(0, 1);
        } else {
            notifyItemRangeInserted(0, 1);
        }
    }

    public boolean isVisible() {
        return mVisible;
    }

    @Override
    public void onBindView(View view) {
        if (!mShouldApplyGlifExpressiveStyle) {
            LayoutStyler.applyPartnerCustomizationLayoutPaddingStyle(view);
        }
        if (mIsInlineSearchEnabled) {
            view.setFocusable(false);
            view.setClickable(false);
        }
        TextView title =
                view.findViewById(com.google.android.settings.localepicker.R.id.search_bar_title);
        EditText editText = title instanceof EditText ? (EditText) title : null;
        View clearButton =
                view.findViewById(com.google.android.settings.localepicker.R.id.clear_search_query);
        if (editText != null) {
            if (!editText.getText().toString().equals(mQuery)) {
                editText.setText(mQuery);
                editText.setSelection(mQuery.length());
            }
            boolean hasQuery = mQuery.length() > 0;
            if (mIsInlineSearchEnabled) {
                int bottomMargin = mIsSearchingState ? dpToPx(view.getContext(), 16) : 0;
                if (view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams layoutParams
                        && layoutParams.bottomMargin != bottomMargin) {
                    layoutParams.bottomMargin = bottomMargin;
                    view.setLayoutParams(layoutParams);
                }
                view.setPadding(
                        view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), 0);
            } else {
                view.setPadding(
                        view.getPaddingLeft(),
                        view.getPaddingTop(),
                        view.getPaddingRight(),
                        hasQuery ? dpToPx(view.getContext(), 16) : 0);
            }
            if (mTextWatcher != null) {
                editText.removeTextChangedListener(mTextWatcher);
            }
            if (mInternalTextWatcher != null) {
                editText.removeTextChangedListener(mInternalTextWatcher);
            }
            if (mTextWatcher != null) {
                editText.setFocusable(true);
                editText.setFocusableInTouchMode(true);
                editText.setClickable(true);
                editText.setCursorVisible(true);
                editText.addTextChangedListener(mTextWatcher);
                if (clearButton != null) {
                    clearButton.setOnClickListener(v -> editText.setText(""));
                    clearButton.setVisibility(hasQuery ? View.VISIBLE : View.GONE);
                    mInternalTextWatcher =
                            new TextWatcher() {
                                @Override
                                public void beforeTextChanged(
                                        CharSequence s, int start, int count, int after) {}

                                @Override
                                public void onTextChanged(
                                        CharSequence s, int start, int before, int count) {
                                    mQuery = s.toString();
                                    boolean hasText = s.length() > 0;
                                    clearButton.setVisibility(hasText ? View.VISIBLE : View.GONE);
                                    if (mIsInlineSearchEnabled) {
                                        return;
                                    }
                                    view.setPadding(
                                            view.getPaddingLeft(),
                                            view.getPaddingTop(),
                                            view.getPaddingRight(),
                                            hasText ? dpToPx(view.getContext(), 16) : 0);
                                }

                                @Override
                                public void afterTextChanged(Editable s) {}
                            };
                    editText.addTextChangedListener(mInternalTextWatcher);
                }
            } else {
                editText.setFocusable(false);
                editText.setFocusableInTouchMode(false);
                editText.setClickable(false);
                editText.setCursorVisible(false);
                editText.setText("");
                mQuery = "";
                if (!mIsInlineSearchEnabled) {
                    view.setPadding(
                            view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), 0);
                }
                if (clearButton != null) {
                    clearButton.setVisibility(View.GONE);
                    clearButton.setOnClickListener(null);
                }
            }
        }
        Context context = view.getContext();
        if (Settings.Secure.getInt(context.getContentResolver(), "user_setup_complete", 0) != 1) {
            ItemStyler.applyFocusRingDrawable(
                    context, view, ItemStyler.FocusIndicatorShape.RECTANGLE, null);
        }
    }
}
