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
        Log.d(TAG, "init called");
        setLayoutResource(R.layout.customized_illustration_preference);
    }
}
