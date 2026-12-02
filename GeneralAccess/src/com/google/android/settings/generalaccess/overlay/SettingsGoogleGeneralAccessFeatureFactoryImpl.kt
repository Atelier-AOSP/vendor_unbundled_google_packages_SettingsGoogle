/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.generalaccess.overlay

import com.google.android.settings.hardwareinfo.HardwareInfoFeatureProviderGoogleImpl
import com.google.android.settings.overlay.FeatureFactoryImpl

open class SettingsGoogleGeneralAccessFeatureFactoryImpl : FeatureFactoryImpl() {
    override val hardwareInfoFeatureProvider = HardwareInfoFeatureProviderGoogleImpl
}
