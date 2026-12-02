/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.survey;

import com.google.common.collect.ImmutableMap;

/** Product specific data providers for HaTS surveys, keyed by activity name. */
// Stock is abstract only because R8 found no instantiation.
public final class SurveyPsdProviders {

    private SurveyPsdProviders() {}

    // ??? R8 removed the provider value type: stock registers no provider, so nothing names it.
    static ImmutableMap<String, Object> createProvidersMap() {
        return ImmutableMap.<String, Object>builder().build();
    }
}
