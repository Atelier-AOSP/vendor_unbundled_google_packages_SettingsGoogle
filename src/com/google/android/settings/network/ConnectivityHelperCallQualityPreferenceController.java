/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.HelpUtils;
import com.android.settingslib.widget.FooterPreference;

import com.google.android.settings.R;

/** Preference controller for Connectivity Helper call-quality notifications. */
public class ConnectivityHelperCallQualityPreferenceController
        extends ConnectivityHelperBasePreferenceController {
    private static final String LOG_TAG = "ch_callQuality";
    private static final String KEY_PREFERENCE_CATEGORY =
            "connectivity_helper_call_quality_category";
    private static final String KEY_PREFERENCE_FOOTER = "connectivity_helper_footer";
    private static final String KEY_ON_DEVICE_NOTIFICATIONS = "on_device_notifications";

    public ConnectivityHelperCallQualityPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        PreferenceCategory category = screen.findPreference(KEY_PREFERENCE_CATEGORY);
        category.setVisible(isAvailable());
        FooterPreference footer = screen.findPreference(KEY_PREFERENCE_FOOTER);
        footer.setVisible(isAvailable());
        String helpUrl = mContext.getString(R.string.help_url_connectivity_helper);
        if (!TextUtils.isEmpty(helpUrl)) {
            footer.setLearnMoreAction(v -> {
                Intent intent =
                        HelpUtils.getHelpIntent(
                                mContext,
                                mContext.getString(R.string.help_url_connectivity_helper),
                                getClass().getName());
                ((Activity) mContext).startActivityForResult(intent, 0);
            });
        }
    }

    @Override
    public String getKeyName() {
        return KEY_ON_DEVICE_NOTIFICATIONS;
    }

    @Override
    public String getLogTag() {
        return LOG_TAG;
    }

    @Override
    public boolean getDefaultValue() {
        return mContext.getResources()
                .getBoolean(R.bool.config_connectivity_helper_call_quality_default_value);
    }

    @Override
    public boolean getDeviceSupport() {
        return mContext.getResources()
                .getBoolean(R.bool.config_show_connectivity_helper_call_quality);
    }
}
