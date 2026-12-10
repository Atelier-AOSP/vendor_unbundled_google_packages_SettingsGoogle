/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.accessibility;

import android.app.settings.SettingsEnums;

import androidx.annotation.Nullable;

import com.android.settings.accessibility.AccessibilityFeedbackFeatureProvider;

import com.google.common.collect.ImmutableMap;

public class AccessibilityFeedbackFeatureProviderGoogleImpl
        implements AccessibilityFeedbackFeatureProvider {
    private static final ImmutableMap<Integer, String> FEEDBACK_MAP =
            ImmutableMap.<Integer, String>builder()
                    .put(
                            SettingsEnums.ACCESSIBILITY_TEXT_READING_OPTIONS,
                            "com.google.android.settings.intelligence.TEXT_READING_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_COLOR_AND_MOTION,
                            "com.google.android.settings.intelligence.COLOR_AND_MOTION_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_TOGGLE_SCREEN_MAGNIFICATION,
                            "com.google.android.settings.intelligence.TOGGLE_SCREEN_MAGNIFICATION_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_TOGGLE_DALTONIZER,
                            "com.google.android.settings.intelligence.DALTONIZER_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_COLOR_INVERSION_SETTINGS,
                            "com.google.android.settings.intelligence.COLOR_INVERSION_COLORS_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_COLOR_FILTER_SETTINGS,
                            "com.google.android.settings.intelligence.COLOR_FILTER_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.DARK_UI_SETTINGS,
                            "com.google.android.settings.intelligence.DARK_UI_SETTINGS_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_HEARING_AID_SETTINGS,
                            "com.google.android.settings.intelligence.HEARING_AID_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_HEARING_DEVICES_ASHA_FEEDBACK,
                            "com.google.android.settings.intelligence.HEARING_AID_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_HEARING_DEVICES_HAP_FEEDBACK,
                            "com.google.android.settings.intelligence.HEARING_AID_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.ACCESSIBILITY_MENU,
                            "com.google.android.settings.intelligence.ACCESSIBILITY_MENU_FEEDBACK_REQUEST")
                    .put(
                            SettingsEnums.VOICE_ACCESS,
                            "com.google.android.settings.intelligence.VOICE_ACCESS_FEEDBACK_REQUEST")
                    .build();

    private static final ImmutableMap<Integer, String> TRIGGER_ID_MAP =
            ImmutableMap.<Integer, String>builder()
                    .put(SettingsEnums.ACCESSIBILITY_TEXT_READING_OPTIONS, "a11y_text_reading")
                    .put(SettingsEnums.ACCESSIBILITY_COLOR_AND_MOTION, "a11y_color_and_motion")
                    .put(
                            SettingsEnums.ACCESSIBILITY_TOGGLE_SCREEN_MAGNIFICATION,
                            "a11y_magnification")
                    .put(SettingsEnums.ACCESSIBILITY_TOGGLE_DALTONIZER, "a11y_color_correction")
                    .put(
                            SettingsEnums.ACCESSIBILITY_COLOR_INVERSION_SETTINGS,
                            "a11y_color_inversion")
                    .put(SettingsEnums.ACCESSIBILITY_COLOR_FILTER_SETTINGS, "a11y_color_filter")
                    .put(SettingsEnums.DARK_UI_SETTINGS, "a11y_dark_theme")
                    .put(SettingsEnums.ACCESSIBILITY_HEARING_AID_SETTINGS, "hearing_aids")
                    .put(
                            SettingsEnums.ACCESSIBILITY_HEARING_DEVICES_ASHA_FEEDBACK,
                            "hearing_aids_asha")
                    .put(
                            SettingsEnums.ACCESSIBILITY_HEARING_DEVICES_HAP_FEEDBACK,
                            "hearing_aids_hap")
                    .put(SettingsEnums.ACCESSIBILITY_MENU, "a11y_menu")
                    .put(SettingsEnums.VOICE_ACCESS, "voice_access")
                    .build();

    @Override
    @Nullable
    public String getCategory(int pageId) {
        if (pageId == SettingsEnums.PAGE_UNKNOWN) {
            return null;
        }
        return FEEDBACK_MAP.getOrDefault(pageId, null);
    }

    @Override
    @Nullable
    public String getTriggerId(int pageId) {
        if (pageId == SettingsEnums.PAGE_UNKNOWN) {
            return null;
        }
        return TRIGGER_ID_MAP.getOrDefault(pageId, "a11y_general");
    }
}
