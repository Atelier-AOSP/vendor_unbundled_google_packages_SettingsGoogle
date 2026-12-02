/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.content.Context
import android.os.UserHandle
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.google.android.settings.system.lights.domain.LightAnimationSettingStore
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker

class LightAnimationsFeedbackController(context: Context, preferenceKey: String) :
    TogglePreferenceController(context, preferenceKey) {

    private val lightChecker by lazy { LightAvailabilityChecker(mContext) }
    private val settingStore by lazy { LightAnimationSettingStore(mContext) }
    private var userHandle: UserHandle? = null

    fun setUserHandle(userHandle: UserHandle?) {
        this.userHandle = userHandle
    }

    private val targetUserId: Int
        get() = userHandle?.identifier ?: UserHandle.myUserId()

    override fun isChecked(): Boolean = settingStore.isLightAnimationFeedbackEnabled(targetUserId)

    override fun setChecked(isChecked: Boolean): Boolean =
        settingStore.setLightAnimationFeedbackEnabled(isChecked, targetUserId)

    override fun getAvailabilityStatus(): Int =
        if (lightChecker.hasLightAnimationFeedbackLights()) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_system
}
