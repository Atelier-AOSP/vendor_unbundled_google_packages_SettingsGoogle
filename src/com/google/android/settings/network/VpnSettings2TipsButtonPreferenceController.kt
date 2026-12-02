/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network

import android.content.Context
import com.google.android.settings.tips.TipsButtonPreferenceController

/** Pixel Tips button on the VPN settings page. */
class VpnSettings2TipsButtonPreferenceController(context: Context, preferenceKey: String) :
    TipsButtonPreferenceController(context, preferenceKey, VPN_TIP_ID) {

    private companion object {
        const val VPN_TIP_ID = "tips_vpn_g1_2"
    }
}
