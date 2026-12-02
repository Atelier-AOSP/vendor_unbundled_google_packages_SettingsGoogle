/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.dashboard.suggestions;

import android.content.ComponentName;

import androidx.fragment.app.Fragment;

import com.android.settings.dashboard.suggestions.SuggestionFeatureProviderImpl;

public class SuggestionFeatureProviderGoogleImpl extends SuggestionFeatureProviderImpl {

    @Override
    public ComponentName getSuggestionServiceComponent() {
        return new ComponentName(
                "com.google.android.settings.intelligence",
                "com.google.android.settings.intelligence.modules.suggestions.SuggestionService");
    }

    @Override
    public Class<? extends Fragment> getSuggestionFragment() {
        return ContextualSuggestionFragment.class;
    }
}
