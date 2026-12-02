/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.external;

import android.provider.Settings;

import com.google.android.settings.external.specialcase.AccessibilitySetting;
import com.google.android.settings.external.specialcase.AdaptiveTimeoutSetting;
import com.google.android.settings.external.specialcase.AutoRotateFaceDetectionSetting;
import com.google.android.settings.external.specialcase.BoldTextSetting;
import com.google.android.settings.external.specialcase.ColorInversionSetting;
import com.google.android.settings.external.specialcase.DataSaverSetting;
import com.google.android.settings.external.specialcase.DeveloperOptionsSetting;
import com.google.android.settings.external.specialcase.ExtremeBatterySaverSetting;
import com.google.android.settings.external.specialcase.HighContrastModeSetting;
import com.google.android.settings.external.specialcase.HotspotSetting;
import com.google.android.settings.external.specialcase.LocationSetting;
import com.google.android.settings.external.specialcase.MagnificationSetting;
import com.google.android.settings.external.specialcase.MobileDataSetting;
import com.google.android.settings.external.specialcase.NfcSetting;
import com.google.android.settings.external.specialcase.NightDisplaySetting;
import com.google.android.settings.external.specialcase.NotificationBubblesSetting;
import com.google.android.settings.external.specialcase.ScreenAttentionSetting;
import com.google.android.settings.external.specialcase.ScreenTimeoutSetting;
import com.google.android.settings.external.specialcase.UsbTetheringSetting;
import com.google.android.settings.external.specialcase.VibrationSetting;
import com.google.android.settings.external.specialcase.WifiSetting;

/** The settings {@link ExternalSettingsManager} handles itself rather than through slices. */
public abstract class InlineSettings {
    public static final AutoRotateFaceDetectionSetting AUTO_ROTATE_FACE_DETECTION_SETTING =
            new AutoRotateFaceDetectionSetting();
    public static final BoldTextSetting BOLD_TEXT_SETTING = new BoldTextSetting();
    public static final ColorInversionSetting COLOR_INVERSION_SETTING = new ColorInversionSetting();
    public static final DataSaverSetting DATA_SAVER_SETTING = new DataSaverSetting();
    public static final DeveloperOptionsSetting DEVELOPER_OPTIONS_SETTING =
            new DeveloperOptionsSetting();
    public static final ExtremeBatterySaverSetting EXTREME_BATTERY_SAVER_SETTING =
            new ExtremeBatterySaverSetting();
    public static final HighContrastModeSetting HIGH_CONTRAST_MODE_SETTING =
            new HighContrastModeSetting();
    public static final HotspotSetting HOTSPOT_SETTING = new HotspotSetting();
    public static final LocationSetting LOCATION_SETTING = new LocationSetting();
    public static final MagnificationSetting MAGNIFY_GESTURE_SETTING =
            new MagnificationSetting(
                    MagnificationSetting.KEY_MAGNIFY_GESTURE,
                    Settings.Secure.ACCESSIBILITY_DISPLAY_MAGNIFICATION_ENABLED);
    public static final MagnificationSetting MAGNIFY_NAVBAR_SETTING =
            new MagnificationSetting(
                    "magnify_navbar",
                    Settings.Secure.ACCESSIBILITY_DISPLAY_MAGNIFICATION_NAVBAR_ENABLED);
    public static final MobileDataSetting MOBILE_DATA_SETTING = new MobileDataSetting();
    public static final NfcSetting NFC_SETTING = new NfcSetting();
    public static final NightDisplaySetting NIGHTDISPLAY_SETTING = new NightDisplaySetting();
    public static final NotificationBubblesSetting NOTIFICATION_BUBBLES_SETTING =
            new NotificationBubblesSetting();
    public static final AdaptiveTimeoutSetting ADAPTIVE_TIMEOUT_SETTING =
            new AdaptiveTimeoutSetting();
    public static final ScreenAttentionSetting SCREEN_ATTENTION_SETTING =
            new ScreenAttentionSetting();
    public static final ScreenTimeoutSetting SCREEN_TIMEOUT_SETTING = new ScreenTimeoutSetting();
    public static final AccessibilitySetting TALKBACK_SETTING =
            new AccessibilitySetting(
                    "talkback",
                    "com.google.android.marvin.talkback/"
                            + "com.google.android.marvin.talkback.TalkBackService");
    public static final UsbTetheringSetting USB_TETHERING_SETTING = new UsbTetheringSetting();
    public static final VibrationSetting VIBRATION_SETTING = new VibrationSetting();
    public static final WifiSetting WIFI_SETTING = new WifiSetting();
}
