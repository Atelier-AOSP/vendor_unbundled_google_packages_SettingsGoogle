/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.util.AttributeSet;

import com.android.settingslib.widget.IllustrationPreference;

public class CustomizedIllustrationPreference24Dp extends IllustrationPreference {
    public CustomizedIllustrationPreference24Dp(Context context) {
        super(context);
        init();
    }

    public CustomizedIllustrationPreference24Dp(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CustomizedIllustrationPreference24Dp(
            Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public CustomizedIllustrationPreference24Dp(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.customized_illustration_preference_24dp);
    }
}
