/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.tasks

import android.content.Context
import com.android.onboarding.common.SETTINGS_GOOGLE_REF
import com.android.onboarding.process.NoOpKeepAliveManager
import com.android.onboarding.tasks.OnboardingTaskManagerServiceBinder
import com.android.onboarding.utils.LazyBuilder
import com.google.android.settings.warranty.SuwWarrantyActivityContract
import com.google.android.settings.warranty.SuwWarrantyTask
import com.google.android.settings.warranty.SuwWarrantyTaskContract
import java.util.function.Supplier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** Onboarding task server of Settings, hosting the setup wizard warranty step. */
class SettingsTasksBinder(contextProvider: Supplier<Context>) :
    OnboardingTaskManagerServiceBinder(
        component = SETTINGS_GOOGLE_REF,
        contextProvider = contextProvider,
        tasks = setOf(Supplier(::SuwWarrantyTask)),
        taskPermissionManager = SettingsTaskPermissionManager(),
        keepAliveManager = NoOpKeepAliveManager(contextProvider),
        coroutineScope = CoroutineScope(Dispatchers.Default),
        providedActivities = setOf(SuwWarrantyActivityContract),
        providedTasks = setOf(SuwWarrantyTaskContract),
    ) {

    companion object :
        LazyBuilder<Context, SettingsTasksBinder>({ context ->
            SettingsTasksBinder(Supplier { context.applicationContext })
        })
}
