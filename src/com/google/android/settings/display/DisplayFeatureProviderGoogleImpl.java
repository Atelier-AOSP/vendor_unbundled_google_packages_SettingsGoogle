/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.display;

import android.content.Context;

import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.display.DisplayFeatureProvider;

public class DisplayFeatureProviderGoogleImpl implements DisplayFeatureProvider {

    @Override
    public TogglePreferenceController createAdditionalPreference(Context context) {
        return new ContextualTimeoutPreferenceController(
                context, ContextualTimeoutPreferenceController.PREFERENCE_KEY);
    }

    @Override
    public void updatePreference(TogglePreferenceController controller) {
        if (controller instanceof ContextualTimeoutPreferenceController) {
            ((ContextualTimeoutPreferenceController) controller).updatePreference();
        }
    }

    @Override
    public void addToScreen(TogglePreferenceController controller, PreferenceScreen screen) {
        if (controller instanceof ContextualTimeoutPreferenceController) {
            ContextualTimeoutPreferenceController contextualTimeoutController =
                    (ContextualTimeoutPreferenceController) controller;
            if (contextualTimeoutController.isContextualTimeoutSupported()) {
                contextualTimeoutController.addToScreen(screen);
            }
        }
    }
}
