/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;

import com.android.settingslib.widget.IllustrationPreference;

public class CustomizedIllustrationPreference extends IllustrationPreference {
    private static final String TAG = "CustomizedIllPref";

    public CustomizedIllustrationPreference(Context context) {
        super(context);
        init();
    }

    public CustomizedIllustrationPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CustomizedIllustrationPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public CustomizedIllustrationPreference(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        Log.d(TAG, "init called");
        setLayoutResource(R.layout.customized_illustration_preference);
    }
}
