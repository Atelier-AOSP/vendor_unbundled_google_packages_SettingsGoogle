/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.connecteddevice.threadnetwork

import android.provider.DeviceConfig
import com.android.settings.connecteddevice.threadnetwork.ThreadNetworkFeatureProvider

class ThreadNetworkFeatureProviderGoogleImpl : ThreadNetworkFeatureProvider {

    override fun isThreadVisible(): Boolean =
        DeviceConfig.getBoolean("thread_network", "ThreadEnablementFeature__default_enabled", false)
}
