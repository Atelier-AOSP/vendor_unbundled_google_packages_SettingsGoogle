/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.biometrics.fingerprint

import android.content.pm.PackageManager
import com.android.settings.R as AR
import com.android.settings.biometrics.fingerprint.FingerprintSettingsFeatureProvider
import com.android.settings.overlay.FeatureFactory
import com.google.android.settings.R

object FingerprintSettingsFeatureProviderGoogle : FingerprintSettingsFeatureProvider() {
    override fun getSettingPageDescription(): Int {
        if (FeatureFactory.appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)) {
            return AR.string.security_settings_fingerprint_description
        }
        return R.string.security_settings_fingerprint_description_no_face
    }

    override fun getSettingPageFooterLearnMoreDescription(): Int {
        return AR.string.security_settings_fingerprint_settings_footer_learn_more
    }
}
