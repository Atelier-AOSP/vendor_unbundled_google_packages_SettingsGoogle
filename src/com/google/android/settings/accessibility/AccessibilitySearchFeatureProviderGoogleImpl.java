/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.content.ComponentName;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;
import com.android.settings.accessibility.AccessibilitySearchFeatureProvider;
import com.android.settingslib.search.SearchIndexableRaw;

import com.google.common.collect.ImmutableMap;

import java.util.List;

public class AccessibilitySearchFeatureProviderGoogleImpl
        implements AccessibilitySearchFeatureProvider {
    private static final ImmutableMap<ComponentName, Integer> COMPONENT_TO_SYNONYMS =
            ImmutableMap.<ComponentName, Integer>builder()
                    .put(
                            new ComponentName(
                                    "com.google.android.marvin.talkback",
                                    "com.google.android.marvin.talkback.TalkBackService"),
                            R.string.keywords_talkback)
                    .put(
                            new ComponentName(
                                    "com.android.systemui.accessibility.accessibilitymenu",
                                    "com.android.systemui.accessibility.accessibilitymenu"
                                            + ".AccessibilityMenuService"),
                            R.string.keywords_accessibility_menu)
                    .put(
                            new ComponentName(
                                    "com.google.android.marvin.talkback",
                                    "com.google.android.accessibility.selecttospeak"
                                            + ".SelectToSpeakService"),
                            R.string.keywords_select_to_speak)
                    .put(
                            new ComponentName(
                                    "com.google.android.marvin.talkback",
                                    "com.android.switchaccess.SwitchAccessService"),
                            R.string.keywords_switch_access)
                    .put(
                            new ComponentName(
                                    "com.google.android.accessibility.switchaccess",
                                    "com.android.switchaccess.SwitchAccessService"),
                            R.string.keywords_switch_access)
                    .put(
                            new ComponentName(
                                    "com.google.android.apps.accessibility.voiceaccess",
                                    "com.google.android.apps.accessibility.voiceaccess"
                                            + ".JustSpeakService"),
                            R.string.keywords_voice_access)
                    .put(
                            new ComponentName(
                                    "com.google.android.accessibility.soundamplifier",
                                    "com.google.android.accessibility.soundamplifier.ui"
                                            + ".SoundAmplifierSettingActivity"),
                            R.string.keywords_sound_amplifier)
                    .put(
                            new ComponentName(
                                    "com.google.audio.hearing.visualization.accessibility.scribe",
                                    "com.google.audio.hearing.visualization.accessibility.scribe"
                                            + ".MainActivity"),
                            R.string.keywords_live_transcribe)
                    .put(
                            new ComponentName(
                                    "com.google.audio.hearing.visualization.accessibility.scribe",
                                    "com.google.audio.hearing.visualization.accessibility.dolphin"
                                            + ".ui.visualizer.TimelineActivity"),
                            R.string.keywords_sound_notifications)
                    .buildOrThrow();

    @Override
    @Nullable
    public List<SearchIndexableRaw> getSearchIndexableRawData(Context context) {
        return null;
    }

    @Override
    @NonNull
    public String getSynonymsForComponent(
            @NonNull Context context, @NonNull ComponentName componentName) {
        if (COMPONENT_TO_SYNONYMS.containsKey(componentName)) {
            return context.getString(COMPONENT_TO_SYNONYMS.get(componentName));
        }
        return "";
    }
}
