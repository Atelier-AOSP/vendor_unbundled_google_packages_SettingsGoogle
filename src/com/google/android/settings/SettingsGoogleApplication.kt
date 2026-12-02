/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings

import android.os.Build
import com.android.settings.SettingsApplication
import com.android.settingslib.metadata.FixedArrayMap
import com.android.settingslib.metadata.PreferenceScreenMetadataFactory
import com.android.settingslib.spa.framework.common.SpaEnvironmentFactory
import com.google.android.libraries.view.hierarchysnapshotter.HierarchySnapshotterBuilder
import com.google.android.settings.spa.SettingsGoogleSpaEnvironment

// Stock is abstract only because R8 saw no direct instantiation.
open class SettingsGoogleApplication : SettingsApplication() {

    override fun onCreate() {
        super.onCreate()
        if (Build.IS_DEBUGGABLE) {
            HierarchySnapshotterBuilder.forContext(applicationContext)
                .withCommonAttributeGenerators()
                .buildAndInstall()
        }
    }

    override fun preferenceScreenFactories():
        FixedArrayMap<String, PreferenceScreenMetadataFactory> =
        super.preferenceScreenFactories().merge(SettingsGoogleScreenCollector.get())

    override fun setSpaEnvironment() {
        SpaEnvironmentFactory.reset(SettingsGoogleSpaEnvironment(this))
    }
}
