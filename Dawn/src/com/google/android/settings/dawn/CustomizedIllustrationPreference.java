/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.util.AttributeSet;

import com.android.settingslib.widget.IllustrationPreference;

public class CustomizedIllustrationPreference extends IllustrationPreference {
    public CustomizedIllustrationPreference(Context context) {
        super(context);
        init(context, null);
    }

    public CustomizedIllustrationPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public CustomizedIllustrationPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    public CustomizedIllustrationPreference(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context, attrs);
    }

    private void init(Context context, AttributeSet attrs) {
        setLayoutResource(R.layout.customized_illustration_preference);
    }
}
