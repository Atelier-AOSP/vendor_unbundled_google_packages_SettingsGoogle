/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.fuelgauge.batterysaver;

import android.content.Context;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceViewHolder;

import com.google.android.settings.R;

/** A divider that expands or collapses the preferences below it. */
public class ExpandDividerPreference extends PreferenceGroup {
    TextView mTextView;
    ImageView mImageView;
    private boolean mIsExpanded = false;

    public ExpandDividerPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.preference_expand_divider);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        mTextView = (TextView) holder.findViewById(R.id.expand_title);
        mImageView = (ImageView) holder.findViewById(R.id.expand_icon);
        refreshUi();
    }

    @Override
    public void onClick() {
        setExpanded(!mIsExpanded);
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        final Bundle state = new Bundle();
        state.putParcelable(null, super.onSaveInstanceState());
        state.putBoolean("expand_state", mIsExpanded);
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        final Bundle bundle = (Bundle) state;
        super.onRestoreInstanceState(bundle.getParcelable(null));
        setExpanded(bundle.getBoolean("expand_state"));
    }

    /** Sets whether the divider is expanded and refreshes its icon and title. */
    public void setExpanded(boolean expanded) {
        mIsExpanded = expanded;
        refreshUi();
    }

    void refreshUi() {
        if (mImageView != null) {
            mImageView.setImageResource(
                    mIsExpanded
                            ? com.android.settings.R.drawable.ic_settings_expand_less
                            : com.android.settings.R.drawable.ic_settings_expand_more);
        }
        if (mTextView != null) {
            mTextView.setText(getTitle());
            mTextView.setContentDescription(
                    mTextView
                            .getContext()
                            .getString(
                                    mIsExpanded
                                            ? R.string.smart_battery_a11y_expand_label
                                            : R.string.smart_battery_a11y_collapse_label));
        }
    }
}
