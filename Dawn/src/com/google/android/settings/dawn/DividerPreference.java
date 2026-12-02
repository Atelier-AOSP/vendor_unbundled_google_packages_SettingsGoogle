/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dawn;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.Preference;

import com.android.settingslib.widget.GroupSectionDividerMixin;

public class DividerPreference extends Preference implements GroupSectionDividerMixin {
    public DividerPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.divider_preference);
    }
}
