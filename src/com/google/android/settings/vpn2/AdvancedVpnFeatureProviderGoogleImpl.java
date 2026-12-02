/*
 * SPDX-FileCopyrightText: 2022 The Android Open Source Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.vpn2;

import android.content.Context;

import com.android.settings.vpn2.AdvancedVpnFeatureProviderImpl;

import com.google.android.settings.R;

/** Feature provider implementation for advanced vpn. */
public class AdvancedVpnFeatureProviderGoogleImpl extends AdvancedVpnFeatureProviderImpl {
    @Override
    public String getAdvancedVpnPackageName() {
        return "com.google.android.apps.privacy.wildlife";
    }

    @Override
    public boolean isAdvancedVpnSupported(Context context) {
        return context.getResources()
                .getBoolean(com.android.settings.R.bool.config_advanced_vpn_enabled);
    }

    @Override
    public String getAdvancedVpnPreferenceGroupTitle(Context context) {
        return context.getString(R.string.advanced_vpn_preference_group_title);
    }

    @Override
    public String getVpnPreferenceGroupTitle(Context context) {
        return context.getString(R.string.vpn_preference_group_title);
    }

    @Override
    public boolean isAdvancedVpnRemovable() {
        return false;
    }

    @Override
    public boolean isDisconnectDialogEnabled() {
        return false;
    }
}
