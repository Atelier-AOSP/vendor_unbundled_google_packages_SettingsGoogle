/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.password

import com.android.settings.password.LockSettingsFeatureProvider
import com.android.settings.password.metrics.LockSettingsLogger
import com.google.android.settings.password.metrics.LockSettingsLoggerImpl

class LockSettingsFeatureProviderGoogleImpl : LockSettingsFeatureProvider {
    private var lockSettingsLogger: LockSettingsLogger? = null

    override fun getLockSettingsLogger(): LockSettingsLogger =
        lockSettingsLogger ?: LockSettingsLoggerImpl().also { lockSettingsLogger = it }
}
