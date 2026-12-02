/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.app.settings.SettingsEnums;
import android.content.ComponentName;

import androidx.annotation.Nullable;

import com.android.settings.accessibility.AccessibilityPageIdFeatureProvider;

import com.google.common.collect.ImmutableMap;

public class AccessibilityPageIdFeatureProviderGoogleImpl
        implements AccessibilityPageIdFeatureProvider {
    private static final ComponentName TALKBACK_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.marvin.talkback",
                    "com.google.android.marvin.talkback.TalkBackService");
    private static final ComponentName ACCESSIBILITY_MENU_COMPONENT_NAME =
            new ComponentName(
                    "com.android.systemui.accessibility.accessibilitymenu",
                    "com.android.systemui.accessibility.accessibilitymenu.AccessibilityMenuService");
    private static final ComponentName SELECT_TO_SPEAK_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.marvin.talkback",
                    "com.google.android.accessibility.selecttospeak.SelectToSpeakService");
    private static final ComponentName SWITCH_ACCESS_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.accessibility.switchaccess",
                    "com.android.switchaccess.SwitchAccessService");
    private static final ComponentName VOICE_ACCESS_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.apps.accessibility.voiceaccess",
                    "com.google.android.apps.accessibility.voiceaccess.JustSpeakService");
    private static final ComponentName SOUND_AMPLIFIER_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.accessibility.soundamplifier",
                    "com.google.android.accessibility.soundamplifier.ui.SoundAmplifierSettingActivity");
    private static final ComponentName LIVE_TRANSCRIBE_COMPONENT_NAME =
            new ComponentName(
                    "com.google.audio.hearing.visualization.accessibility.scribe",
                    "com.google.audio.hearing.visualization.accessibility.scribe.MainActivity");
    private static final ComponentName SOUND_NOTIFICATIONS_COMPONENT_NAME =
            new ComponentName(
                    "com.google.audio.hearing.visualization.accessibility.scribe",
                    "com.google.audio.hearing.visualization.accessibility.dolphin.ui.visualizer"
                            + ".TimelineActivity");
    private static final ComponentName ACCESSIBILITY_SCANNER_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.apps.accessibility.auditor",
                    "com.google.android.apps.accessibility.auditor.ScannerService");
    private static final ComponentName ACTION_BLOCKS_COMPONENT_NAME =
            new ComponentName(
                    "com.google.android.apps.accessibility.maui.actionblocks",
                    "com.google.android.apps.accessibility.maui.actionblocks.service"
                            + ".ActionBlocksService");
    private static final ComponentName MAGNIFIER_COMPONENT_NAME =
            new ComponentName(
                    MagnifierPreferenceController.MAGNIFIER_PACKAGE_NAME,
                    "com.google.android.apps.accessibility.magnifier.home.HomeActivity");
    private static final ComponentName PROJECT_RELATE_COMPONENT_NAME =
            new ComponentName(
                    "com.google.research.projectrelate",
                    "com.google.speech.projectrelate.InitialActivity");

    private static final ImmutableMap<ComponentName, Integer> PAGE_ID_MAP =
            ImmutableMap.<ComponentName, Integer>builder()
                    .put(TALKBACK_COMPONENT_NAME, SettingsEnums.TALKBACK)
                    .put(ACCESSIBILITY_MENU_COMPONENT_NAME, SettingsEnums.ACCESSIBILITY_MENU)
                    .put(SELECT_TO_SPEAK_COMPONENT_NAME, SettingsEnums.SELECT_TO_SPEAK)
                    .put(SWITCH_ACCESS_COMPONENT_NAME, SettingsEnums.SWITCH_ACCESS)
                    .put(VOICE_ACCESS_COMPONENT_NAME, SettingsEnums.VOICE_ACCESS)
                    .put(SOUND_AMPLIFIER_COMPONENT_NAME, SettingsEnums.SOUND_AMPLIFIER)
                    .put(LIVE_TRANSCRIBE_COMPONENT_NAME, SettingsEnums.LIVE_TRANSCRIBE)
                    .put(SOUND_NOTIFICATIONS_COMPONENT_NAME, SettingsEnums.SOUND_NOTIFICATIONS)
                    .put(ACCESSIBILITY_SCANNER_COMPONENT_NAME, SettingsEnums.ACCESSIBILITY_SCANNER)
                    .put(ACTION_BLOCKS_COMPONENT_NAME, SettingsEnums.ACTION_BLOCKS)
                    .put(MAGNIFIER_COMPONENT_NAME, SettingsEnums.MAGNIFIER)
                    .put(PROJECT_RELATE_COMPONENT_NAME, SettingsEnums.PROJECT_RELATE)
                    .build();

    @Override
    public int getCategory(@Nullable ComponentName componentName) {
        if (componentName == null) {
            return SettingsEnums.ACCESSIBILITY_SERVICE;
        }
        return PAGE_ID_MAP.getOrDefault(componentName, SettingsEnums.ACCESSIBILITY_SERVICE);
    }
}
