/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.google.android.material.button.MaterialButton;

public class CustomizedButtonPreference extends Preference {
    private CharSequence mButtonText;
    private boolean mChecked;
    private boolean mCheckedSet;
    private View.OnClickListener mClickListener;
    private TextView mContent;
    private MaterialButton mMaterialButton;
    private CharSequence mNegativeContentText;
    private CharSequence mNegativeTitleText;
    private CharSequence mPositiveContentText;
    private CharSequence mPositiveTitleText;
    private TextView mTitle;

    public CustomizedButtonPreference(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public CustomizedButtonPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public CustomizedButtonPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CustomizedButtonPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.customized_preference_button);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        mTitle = (TextView) holder.findViewById(android.R.id.title);
        mContent = (TextView) holder.findViewById(android.R.id.summary);
        mMaterialButton = (MaterialButton) holder.findViewById(R.id.button_text);
        mMaterialButton.setOnClickListener(mClickListener);
        mTitle.setText(isChecked() ? mNegativeTitleText : mPositiveTitleText);
        mContent.setText(isChecked() ? mNegativeContentText : mPositiveContentText);
        mMaterialButton.setText(mButtonText);
    }

    public void setButtonText(CharSequence text) {
        mButtonText = text;
    }

    public void setPositiveTitleText(CharSequence text) {
        mPositiveTitleText = text;
    }

    public void setNegativeTitleText(CharSequence text) {
        mNegativeTitleText = text;
    }

    public void setPositiveContentText(CharSequence text) {
        mPositiveContentText = text;
    }

    public void setNegativeContentText(CharSequence text) {
        mNegativeContentText = text;
    }

    public void setOnClickListener(View.OnClickListener listener) {
        mClickListener = listener;
    }

    public void setChecked(boolean checked) {
        boolean changed = mChecked != checked;
        if (changed || !mCheckedSet) {
            mChecked = checked;
            mCheckedSet = true;
            persistBoolean(checked);
            if (changed) {
                notifyChanged();
            }
        }
    }

    public boolean isChecked() {
        return mChecked;
    }
}
