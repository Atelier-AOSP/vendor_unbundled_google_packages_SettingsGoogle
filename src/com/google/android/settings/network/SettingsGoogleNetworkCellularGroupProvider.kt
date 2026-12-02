/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.network

import androidx.compose.runtime.Composable
import com.android.settings.spa.network.NetworkCellularGroupProvider

/** Google override of [NetworkCellularGroupProvider] adding Connectivity Helper settings. */
class SettingsGoogleNetworkCellularGroupProvider : NetworkCellularGroupProvider() {

    @Composable
    override fun OtherSection() {
        ConnectivityHelperCallQualityImpl()
    }
}
