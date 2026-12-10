/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.tasks

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Binds the setup wizard to [SettingsTasksBinder]. */
class SettingsTasksService : Service() {
    override fun onBind(intent: Intent): IBinder = SettingsTasksBinder.invoke(applicationContext)
}
