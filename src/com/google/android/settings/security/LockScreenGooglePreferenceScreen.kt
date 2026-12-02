/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.security

import android.content.Context
import com.android.settings.security.LockScreenPreferenceScreen
import kotlinx.coroutines.CoroutineScope

class LockScreenGooglePreferenceScreen(context: Context) : LockScreenPreferenceScreen(context) {

    override fun getPreferenceHierarchy(context: Context, coroutineScope: CoroutineScope) =
        super.getPreferenceHierarchy(context, coroutineScope)

    override fun isFlagEnabled(context: Context) = true
}
