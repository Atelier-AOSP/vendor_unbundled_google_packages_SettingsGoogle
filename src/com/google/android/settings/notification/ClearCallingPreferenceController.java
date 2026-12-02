/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.media.AudioManager;

import com.android.settings.core.BasePreferenceController;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;

/**
 * Sound settings entry to Clear Calling. Also loads or unloads the Clear Calling audio effect to
 * follow the CcaConfig__is_enabled flag.
 */
public class ClearCallingPreferenceController extends BasePreferenceController {
    static final String CCA_ENABLED_FLAG = "CcaConfig__is_enabled";
    static final String CCA_LOADED = "pixel_cca_unsupported=false";
    static final String CCA_STATUS_OFF = "cca_pixel_enabled=false";
    static final String CCA_UNLOADED = "pixel_cca_unsupported=true";
    static final String CCA_UNSUPPORTED_KEY = "pixel_cca_unsupported";

    private final AudioManager mAudioManager;

    public ClearCallingPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mAudioManager = context.getSystemService(AudioManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        if (!mContext.getResources().getBoolean(R.bool.config_clear_calling_enabled)) {
            return UNSUPPORTED_ON_DEVICE;
        }
        boolean enabled =
                PhenotypeProxy.getBooleanFlagByPackageAndKey(
                        mContext,
                        mContext.getString(
                                com.android.settings.R.string
                                        .config_settingsintelligence_package_name),
                        CCA_ENABLED_FLAG,
                        true);
        if (!enabled) {
            if (mAudioManager.getParameters(CCA_UNSUPPORTED_KEY).contains(CCA_LOADED)) {
                mAudioManager.setParameters(CCA_UNLOADED);
            } else if (!mAudioManager.getParameters(CCA_UNSUPPORTED_KEY).contains(CCA_UNLOADED)) {
                mAudioManager.setParameters(CCA_STATUS_OFF);
            }
            return UNSUPPORTED_ON_DEVICE;
        }
        if (mAudioManager.getParameters(CCA_UNSUPPORTED_KEY).contains(CCA_UNLOADED)) {
            mAudioManager.setParameters(CCA_LOADED);
        }
        return AVAILABLE;
    }
}
