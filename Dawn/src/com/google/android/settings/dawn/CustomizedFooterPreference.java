/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.widget.FooterPreference;

public class CustomizedFooterPreference extends FooterPreference {
    private static final String KEY_CUSTOMIZED_FOOTER = "customized_footer_preference";
    // Same as FooterPreference.ORDER_FOOTER, which is package-private.
    private static final int ORDER_FOOTER = Integer.MAX_VALUE - 1;

    private CharSequence mMainTitle;

    public CustomizedFooterPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CustomizedFooterPreference(Context context) {
        this(context, null);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.customized_preference_footer);
        setOrder(ORDER_FOOTER);
        if (TextUtils.isEmpty(getKey())) {
            setKey(KEY_CUSTOMIZED_FOOTER);
        }
        setSelectable(false);
        setPersistent(false);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View iconFrame = holder.itemView.findViewById(R.id.icon_frame);
        if (iconFrame != null) {
            iconFrame.setVisibility(View.GONE);
        }
        TextView mainTitle = holder.itemView.findViewById(R.id.main_title);
        if (mainTitle == null || TextUtils.isEmpty(mMainTitle)) {
            return;
        }
        mainTitle.setText(mMainTitle);
    }

    public void setMainTitle(CharSequence mainTitle) {
        mMainTitle = mainTitle;
    }
}
