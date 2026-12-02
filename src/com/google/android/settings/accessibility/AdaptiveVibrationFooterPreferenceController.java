/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.Context;
import android.text.TextUtils;

import androidx.preference.PreferenceScreen;

import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.widget.FooterPreference;

import com.google.android.settings.R;

public class AdaptiveVibrationFooterPreferenceController extends BasePreferenceController {

    public AdaptiveVibrationFooterPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE_UNSEARCHABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        setupFooter(screen.findPreference(getPreferenceKey()));
    }

    void setupFooter(FooterPreference footerPreference) {
        final String contentDescription =
                mContext.getString(
                        R.string.help_footer_content_description,
                        mContext.getString(R.string.adaptive_vibration_title),
                        mContext.getString(R.string.adaptive_vibration_footer));
        if (TextUtils.isEmpty(contentDescription)) {
            return;
        }
        footerPreference.setContentDescription(contentDescription);
    }
}
