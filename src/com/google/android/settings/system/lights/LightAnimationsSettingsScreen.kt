/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import com.android.settings.R as AR
import com.android.settings.core.PreferenceScreenMixin
import com.android.settings.utils.DesktopSettingsUtils
import com.android.settings.utils.makeLaunchIntent
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceCategory
import com.android.settingslib.metadata.PreferenceHierarchy
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.preferenceHierarchy
import com.android.settingslib.metadata.preferencesapi.Stability
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.widget.FooterPreference
import com.android.settingslib.widget.IllustrationPreference
import com.android.settingslib.widget.TopIntroPreference
import com.google.android.settings.R
import com.google.android.settings.system.lights.domain.LightAvailabilityChecker
import kotlinx.coroutines.CoroutineScope

class LightAnimationsSettingsScreen : PreferenceScreenMixin, PreferenceAvailabilityProvider {

    override val key: String
        get() = KEY

    override val title: Int
        get() =
            if (LightAvailabilityChecker.isFeatureEnabled()) {
                R.string.light_animations_title
            } else {
                R.string.disabled_purpose
            }

    override val summary: Int
        get() =
            if (LightAvailabilityChecker.isFeatureEnabled()) {
                R.string.light_animations_summary
            } else {
                R.string.disabled_purpose
            }

    override val purpose: Int
        get() =
            if (LightAvailabilityChecker.isFeatureEnabled()) {
                R.string.light_animations_purpose
            } else {
                R.string.disabled_purpose
            }

    override val highlightMenuKey: Int
        get() = AR.string.menu_key_system

    override val keywords: Int
        get() = R.string.keywords_light_animations_settings

    override val availabilityDescription = "The device must have hardware lights."

    override fun getMetricsCategory() = SettingsEnums.LIGHT_ANIMATIONS_FRAGMENT

    override fun getLaunchIntent(context: Context, metadata: PreferenceMetadata?): Intent? =
        makeLaunchIntent(context, LightAnimationsSettingsActivity::class.java, metadata?.key)

    override fun isAvailable(context: Context) =
        LightAvailabilityChecker.isFeatureEnabled() &&
            LightAvailabilityChecker(context).deviceHasLights()

    override fun getAvailabilityStability() = Stability.STABLE_UNTIL_APK_UPDATE

    override fun fragmentClass() = LightAnimationsSettingsProfileSelectFragment::class.java

    override fun getPreferenceHierarchy(
        context: Context,
        coroutineScope: CoroutineScope,
    ): PreferenceHierarchy {
        val userId = arguments?.getParcelable(Intent.EXTRA_USER, UserHandle::class.java)?.identifier
        val isDesktop = DesktopSettingsUtils.shouldShowTopLevelDeviceCategory(context)
        if (!LightAvailabilityChecker.isFeatureEnabled()) return preferenceHierarchy(context) {}
        return preferenceHierarchy(context) {
            +LightAnimationsTopIntroPreference()
            +LightAnimationsMainSwitchPreference(userId)
            if (!isDesktop) +LightAnimationsIllustrationPreference()
            if (isDesktop) {
                +LightAnimationsFeedbackPreference(userId)
            } else {
                +PreferenceCategory(
                    KEY_CATEGORY_WHEN_TO_USE,
                    R.string.light_animations_category_when_to_use,
                    R.string.light_animations_category_when_to_use,
                ) +=
                    {
                        +LightAnimationsFeedbackPreference(userId)
                        +LightAnimationsFavoriteCallsPreference(userId)
                        if (LightAvailabilityChecker(context).hasFavoriteMessageLights()) {
                            +LightAnimationsFavoriteMessagesPreference(userId)
                        }
                    }
            }
            +LightAnimationsFooterPreference()
        }
    }

    companion object {
        const val KEY = "light_animations_settings"
        private const val KEY_CATEGORY_WHEN_TO_USE = "light_animations_category_when_to_use"
    }
}

class LightAnimationsTopIntroPreference : PreferenceMetadata, PreferenceBinding {
    override val key: String
        get() = "light_animations_intro"

    override val title: Int
        get() = R.string.light_animations_description

    override val purpose: Int
        get() = R.string.light_animations_description

    override val indexable: Boolean
        get() = false

    override fun createWidget(context: Context) = TopIntroPreference(context)
}

class LightAnimationsIllustrationPreference : PreferenceMetadata, PreferenceBinding {
    override val key: String
        get() = "light_animations_illustration"

    override val purpose: Int
        get() = R.string.light_animations_title

    override val indexable: Boolean
        get() = false

    override fun createWidget(context: Context) =
        IllustrationPreference(context).apply {
            setLottieAnimationResId(R.raw.light_animations_main_illustration)
            setContentDescription(R.string.light_animations_illustration_content_description)
        }
}

class LightAnimationsFooterPreference : PreferenceMetadata, PreferenceBinding {
    override val key: String
        get() = "light_animations_footer"

    override val title: Int
        get() = R.string.light_animations_footer_note

    override val purpose: Int
        get() = R.string.light_animations_footer_note

    override val indexable: Boolean
        get() = false

    override fun createWidget(context: Context) =
        FooterPreference(context).apply { isSelectable = false }
}
