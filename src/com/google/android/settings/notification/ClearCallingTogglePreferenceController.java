/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.notification;

import android.content.Context;
import android.media.AudioManager;

import com.android.settings.core.TogglePreferenceController;

import com.google.android.settings.R;
import com.google.android.settings.experiments.PhenotypeProxy;

/** Turns the Clear Calling audio effect on or off through an audio HAL parameter. */
public class ClearCallingTogglePreferenceController extends TogglePreferenceController {
    private static final String CCA_ENABLED_FLAG = "CcaConfig__is_enabled";
    private static final String CCA_STATUS_KEY = "cca_pixel_enabled";
    private static final String CCA_STATUS_OFF = "cca_pixel_enabled=false";
    static final String CCA_STATUS_ON = "cca_pixel_enabled=true";

    private final AudioManager mAudioManager;

    public ClearCallingTogglePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mAudioManager = context.getSystemService(AudioManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        if (!mContext.getResources().getBoolean(R.bool.config_clear_calling_enabled)) {
            return DISABLED_DEPENDENT_SETTING;
        }
        return PhenotypeProxy.getBooleanFlagByPackageAndKey(
                        mContext,
                        mContext.getString(
                                com.android.settings.R.string
                                        .config_settingsintelligence_package_name),
                        CCA_ENABLED_FLAG,
                        true)
                ? AVAILABLE
                : DISABLED_DEPENDENT_SETTING;
    }

    @Override
    public boolean isChecked() {
        return mAudioManager.getParameters(CCA_STATUS_KEY).contains(CCA_STATUS_ON);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        mAudioManager.setParameters(isChecked ? CCA_STATUS_ON : CCA_STATUS_OFF);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return com.android.settings.R.string.menu_key_sound;
    }
}
