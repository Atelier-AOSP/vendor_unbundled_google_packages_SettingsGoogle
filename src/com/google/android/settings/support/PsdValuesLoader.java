/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.support;

import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Debug;
import android.os.SystemProperties;
import android.os.UserManager;
import android.os.storage.StorageManager;
import android.os.storage.VolumeInfo;
import android.provider.Settings;
import android.telephony.CellInfo;
import android.telephony.CellInfoCdma;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.CellSignalStrengthCdma;
import android.telephony.CellSignalStrengthGsm;
import android.telephony.CellSignalStrengthLte;
import android.telephony.CellSignalStrengthWcdma;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.telephony.ims.ImsMmTelManager;
import android.telephony.ims.feature.MmTelFeature;
import android.telephony.ims.stub.ImsRegistrationImplBase;
import android.text.format.DateUtils;
import android.util.Log;

import androidx.annotation.VisibleForTesting;

import com.android.settings.connecteddevice.usb.UsbBackend;
import com.android.settings.overlay.FeatureFactory;

import com.google.android.settings.experiments.GServicesProxy;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Collects the device state sent as product specific data with help and feedback requests.
 *
 * <p>Stock extends AsyncLoader, but R8 removed every instance member; only the static helpers
 * remain, so this keeps them without the loader base class.
 */
public abstract class PsdValuesLoader {
    private static final String TAG = "PsdValuesLoader";
    private static final boolean DEBUG = Log.isLoggable(TAG, Log.DEBUG);
    private static final SimpleDateFormat DATE_FORMATTER =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);

    // ???: names of the request types not recoverable. Support sends TYPE_SUPPORT and
    // ExternalSettingsProvider TYPE_EXTERNAL; nothing in stock sends TYPE_ACTIVATION.
    static final int TYPE_SUPPORT = 0;
    static final int TYPE_ACTIVATION = 1;
    public static final int TYPE_EXTERNAL = 2;

    private static final long YOUNG_DEVICE_MAX_AGE_DAYS = 30;
    private static final long DEFAULT_PSD_VALUES_SIZE_LIMIT_BYTES = 400000;
    private static final String GSERVICES_PSD_VALUES_SIZE_LIMIT =
            "settingsgoogle:psd_values_size_limit_bytes";
    private static final String GSERVICES_PSD_BATTERY_STATS = "settingsgoogle:psd_battery_stats";
    private static final String BATTERY_STATS_SERVICE = "batterystats";

    static final String NOE_ALARM_MAX_VOLUME = "noe_alarm_max_volume";
    static final String NOE_BATTERY_LEVEL = "noe_battery_level";
    static final String NOE_BATTERY_SCALE = "noe_battery_scale";
    static final String NOE_BATTERY_STATUS = "noe_battery_status";
    static final String NOE_BRIGHTNESS_LEVEL = "noe_brightness_level";
    static final String NOE_CAMERA_VERSION_CODE = "noe_camera_version_code";
    static final String NOE_CAMERA_VERSION_NAME = "noe_camera_version_name";
    static final String NOE_CELLULAR_DBM = "noe_cellular_dbm";
    static final String NOE_CELLULAR_RADIO_TYPE = "noe_cellular_radio_type";
    static final String NOE_CELLULAR_STRENGTH = "noe_cellular_strength";
    static final String NOE_CHARGING_STATUS = "noe_charging_status";
    static final String NOE_DEVICE_ACTIVATION_TIME = "noe_device_activation_time";
    static final String NOE_IMEI = "noe_imei";
    static final String NOE_LOCATION_MODE = "noe_location_mode";
    static final String NOE_MUSIC_MAX_VOLUME = "noe_music_max_volume";
    static final String NOE_NOTIFICATION_MAX_VOLUME = "noe_notification_max_volume";
    static final String NOE_PREVIOUS_OS = "noe_previous_os";
    static final String NOE_RINGER_MAX_VOLUME = "noe_ringer_max_volume";
    static final String NOE_SYSTEM_MAX_VOLUME = "noe_system_max_volume";
    static final String NOE_USB_DATA_ROLE = "noe_usb_data_role";
    static final String NOE_USB_FUNCTIONS = "noe_usb_functions";
    static final String NOE_USB_POWER_ROLE = "noe_usb_power_role";
    static final String NOE_VOICE_CALL_MAX_VOLUME = "noe_voice_call_max_volume";
    static final String NOE_WEAR_VERSION_CODE = "noe_wear_version_code";
    static final String NOE_WEAR_VERSION_NAME = "noe_wear_version_name";
    static final String NOE_WIFI_AVAILABLE = "noe_wifi_available";
    static final String NOE_WIFI_CONNECTED = "noe_wifi_connected";
    static final String NOE_WIFI_SECURITY_KEY_VALID = "noe_wifi_security_key_valid";
    static final String NOE_WIFI_SPEED = "noe_wifi_speed";
    static final String NOE_WIFI_STRENGTH = "noe_wifi_strength";

    @VisibleForTesting static UserManager sUserManager;

    /** Builds the product specific data for the given request type. */
    public static PsdBundle makePsdBundle(Context context, int type) {
        long startTime = System.currentTimeMillis();
        boolean includeDetails = type == TYPE_SUPPORT || type == TYPE_EXTERNAL;
        boolean includeDeviceAge = type == TYPE_SUPPORT || type == TYPE_ACTIVATION;
        ContentResolver contentResolver = context.getContentResolver();
        PackageManager packageManager = context.getPackageManager();
        TelephonyManager telephonyManager = context.getSystemService(TelephonyManager.class);
        WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        Intent batteryIntent =
                context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        String brightnessMode =
                Settings.System.getString(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE);
        String displayTimeout =
                Settings.System.getString(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT);
        LocationManager locationManager =
                (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        String gpsEnabled =
                locationManager != null
                        ? String.valueOf(
                                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
                        : null;

        String networkOperator = null;
        String simState = null;
        String networkType = null;
        String phoneType = null;
        String isVolteAvailable = null;
        if (telephonyManager != null) {
            networkOperator = telephonyManager.getNetworkOperatorName();
            simState = String.valueOf(telephonyManager.getSimState());
            networkType = String.valueOf(telephonyManager.getNetworkType());
            phoneType = String.valueOf(telephonyManager.getPhoneType());
            int subId = SubscriptionManager.getDefaultSubscriptionId();
            if (SubscriptionManager.isValidSubscriptionId(subId)) {
                ImsMmTelManager imsMmTelManager = ImsMmTelManager.createForSubscriptionId(subId);
                try {
                    isVolteAvailable =
                            String.valueOf(
                                    imsMmTelManager.isAvailable(
                                            MmTelFeature.MmTelCapabilities.CAPABILITY_TYPE_VOICE,
                                            ImsRegistrationImplBase.REGISTRATION_TECH_LTE));
                } catch (Exception e) {
                    isVolteAvailable = null;
                }
            }
        }
        String gsfId = String.valueOf(GServicesProxy.getLong(contentResolver, "android_id", 0L));
        String timezone = SystemProperties.get("persist.sys.timezone");

        String systemMaxVolume = null;
        String alarmMaxVolume = null;
        String musicMaxVolume = null;
        String ringerMaxVolume = null;
        String voiceCallMaxVolume = null;
        String notificationMaxVolume = null;
        if (audioManager != null) {
            systemMaxVolume =
                    String.valueOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_SYSTEM));
            alarmMaxVolume =
                    String.valueOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM));
            musicMaxVolume =
                    String.valueOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            ringerMaxVolume =
                    String.valueOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_RING));
            voiceCallMaxVolume =
                    String.valueOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL));
            notificationMaxVolume =
                    String.valueOf(
                            audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION));
        }

        String brightness = null;
        String imei = null;
        String cellularRadioType = null;
        String cellularStrength = null;
        String cellularDbm = null;
        String batteryStats = null;
        String voiceCallVolume = null;
        String notificationVolume = null;
        String systemVolume = null;
        String alarmVolume = null;
        String musicVolume = null;
        String ringerVolume = null;
        String headsetAttached = null;
        String chargingStatus = null;
        String[] usbMode = null;
        String[] wifiExtras = null;
        if (includeDetails) {
            brightness =
                    Settings.System.getString(contentResolver, Settings.System.SCREEN_BRIGHTNESS);
            if (telephonyManager != null) {
                imei = telephonyManager.getImei();
                String[] cellular = getCellularStrength(telephonyManager);
                cellularRadioType = cellular[0];
                cellularStrength = cellular[1];
                cellularDbm = cellular[2];
            }
            batteryStats = dumpBatteryStats(context);
            if (batteryStats != null && DEBUG) {
                Log.d(TAG, String.format("Dump battery stats, length: %d", batteryStats.length()));
            }
            if (audioManager != null) {
                voiceCallVolume =
                        String.valueOf(
                                audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL));
                notificationVolume =
                        String.valueOf(
                                audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION));
                systemVolume =
                        String.valueOf(audioManager.getStreamVolume(AudioManager.STREAM_SYSTEM));
                alarmVolume =
                        String.valueOf(audioManager.getStreamVolume(AudioManager.STREAM_ALARM));
                musicVolume =
                        String.valueOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
                ringerVolume =
                        String.valueOf(audioManager.getStreamVolume(AudioManager.STREAM_RING));
                headsetAttached = String.valueOf(audioManager.isWiredHeadsetOn());
            }
            chargingStatus =
                    String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1));
            usbMode = getUsbMode(context);
            wifiExtras = getWifiExtras(wifiManager);
        }

        String deviceActivationTime = "";
        String deviceUnderThirty = "";
        if (includeDeviceAge) {
            long deviceAgeInDays = getDeviceAgeInDays(contentResolver);
            deviceActivationTime = String.valueOf(deviceAgeInDays);
            deviceUnderThirty = deviceAgeInDays <= YOUNG_DEVICE_MAX_AGE_DAYS ? "1" : "0";
        }

        String[] wifiStatus = getWifiStatus(context);
        String batteryScale =
                String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
        String batteryLevel =
                String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1));
        String locationMode =
                String.valueOf(
                        Settings.Secure.getInt(
                                contentResolver,
                                Settings.Secure.LOCATION_MODE,
                                Settings.Secure.LOCATION_MODE_OFF));
        String[] batteryInfo = readBatteryInfo(batteryIntent, type);
        String[] storage = readStorage(context, includeDetails);
        String[] ram = readRam(context, includeDetails);
        String[] cameraVersion = readVersionInfo(packageManager, "com.google.android.GoogleCamera");
        String[] wearVersion = readVersionInfo(packageManager, "com.google.android.wearable.app");
        String[] googleAppVersion =
                readVersionInfo(packageManager, "com.google.android.googlequicksearchbox");
        String[] playServicesVersion = readVersionInfo(packageManager, "com.google.android.gms");
        String[] playStoreVersion = readVersionInfo(packageManager, "com.android.vending");
        String updateUrl = GServicesProxy.getString(contentResolver, "update_url", "");
        String[] bluetoothInfo = readBluetoothInfo(context);

        PsdBundle.Builder builder =
                new PsdBundle.Builder(
                                context,
                                GServicesProxy.getLong(
                                        contentResolver,
                                        GSERVICES_PSD_VALUES_SIZE_LIMIT,
                                        DEFAULT_PSD_VALUES_SIZE_LIMIT_BYTES))
                        .addSignal("noe_display_name", Build.DISPLAY)
                        .addSignal("noe_type", Build.TYPE)
                        .addSignal("noe_product", Build.PRODUCT)
                        .addSignal("noe_sdk_int", String.valueOf(Build.VERSION.SDK_INT))
                        .addSignal("noe_incremental", Build.VERSION.INCREMENTAL)
                        .addSignal("noe_codename", Build.VERSION.CODENAME)
                        .addSignal("noe_board", Build.BOARD)
                        .addSignal("noe_brand", Build.BRAND)
                        .addSignal("noe_fingerprint", Build.FINGERPRINT)
                        .addSignal("noe_base_os", Build.VERSION.BASE_OS)
                        .addSignal(
                                "noe_preview_sdk_int",
                                String.valueOf(Build.VERSION.PREVIEW_SDK_INT))
                        .addSignal("noe_security_patch", Build.VERSION.SECURITY_PATCH)
                        .addSignal("noe_dump_datetime", DATE_FORMATTER.format(new Date()))
                        .addSignal("noe_timezone", emptyIfNull(timezone))
                        .addSignal("noe_bootloader", Build.BOOTLOADER)
                        .addSignal("noe_radio", Build.getRadioVersion())
                        .addSignal("noe_network_operator", emptyIfNull(networkOperator))
                        .addSignal("noe_network_type", emptyIfNull(networkType))
                        .addSignal("noe_phone_type", emptyIfNull(phoneType))
                        .addSignal("noe_is_volte_available", emptyIfNull(isVolteAvailable))
                        .addSignal("noe_build_id", Build.ID)
                        .addSignal("noe_decimal_gsf_id", gsfId)
                        .addSignal("noe_gps_enabled", gpsEnabled)
                        .addSignal("noe_screen_brightness_mode", emptyIfNull(brightnessMode))
                        .addSignal(NOE_SYSTEM_MAX_VOLUME, emptyIfNull(systemMaxVolume))
                        .addSignal(NOE_ALARM_MAX_VOLUME, emptyIfNull(alarmMaxVolume))
                        .addSignal(NOE_VOICE_CALL_MAX_VOLUME, emptyIfNull(voiceCallMaxVolume))
                        .addSignal(NOE_NOTIFICATION_MAX_VOLUME, emptyIfNull(notificationMaxVolume))
                        .addSignal(NOE_MUSIC_MAX_VOLUME, emptyIfNull(musicMaxVolume))
                        .addSignal(NOE_RINGER_MAX_VOLUME, emptyIfNull(ringerMaxVolume))
                        .addSignal("noe_display_timeout", emptyIfNull(displayTimeout))
                        .addSignal("noe_sim_state", emptyIfNull(simState))
                        .addSignal("noe_good_reboots_last_day", "")
                        .addSignal("noe_bad_reboots_last_day", "")
                        .addSignal("noe_good_reboots_last_week", "")
                        .addSignal("noe_bad_reboots_last_week", "")
                        .addSignal(NOE_LOCATION_MODE, locationMode)
                        .addSignal("noe_wifi_state", readWifiState(context))
                        .addSignal(
                                NOE_WIFI_SECURITY_KEY_VALID,
                                wifiStatus[1].equals("true")
                                        ? wifiStatus[1]
                                        : readWifiSecurityKeyValid(context))
                        .addSignal("noe_battery_health", batteryInfo[0])
                        .addSignal(NOE_BATTERY_LEVEL, batteryLevel)
                        .addSignal(NOE_BATTERY_SCALE, batteryScale)
                        .addSignal("noe_battery_voltage", batteryInfo[2])
                        .addSignal("noe_battery_present", batteryInfo[3])
                        .addSignal("noe_storage_available", storage[0])
                        .addSignal("noe_storage_total", storage[1])
                        .addSignal("noe_ram_available", ram[0])
                        .addSignal("noe_ram_total", ram[1])
                        .addSignal("noe_google_app_version_code", googleAppVersion[0])
                        .addSignal("noe_google_app_version_name", googleAppVersion[1])
                        .addSignal("noe_google_play_services_version_code", playServicesVersion[0])
                        .addSignal("noe_google_play_services_version_name", playServicesVersion[1])
                        .addSignal("noe_google_play_store_version_code", playStoreVersion[0])
                        .addSignal("noe_google_play_store_version_name", playStoreVersion[1])
                        .addSignal("noe_update_url", updateUrl)
                        .addSignal("noe_num_bluetooth_connections", bluetoothInfo[0])
                        .addSignal("noe_bluetooth_enabled", bluetoothInfo[1])
                        .addSignal("noe_is_rooted", String.valueOf(isDeviceRooted()))
                        .addSignal(NOE_CAMERA_VERSION_CODE, cameraVersion[0])
                        .addSignal(NOE_CAMERA_VERSION_NAME, cameraVersion[1])
                        .addSignal(NOE_WEAR_VERSION_CODE, wearVersion[0])
                        .addSignal(NOE_WEAR_VERSION_NAME, wearVersion[1]);
        if (type == TYPE_EXTERNAL) {
            builder.addPairedBluetoothDevices()
                    .addConnectedBluetoothDevicesSignals()
                    .addTopBatteryApps();
        }
        if (type == TYPE_ACTIVATION) {
            builder.addSignal(NOE_DEVICE_ACTIVATION_TIME, deviceActivationTime);
        }
        if (type == TYPE_SUPPORT) {
            builder.addSignal("noe_device_under_thirty", deviceUnderThirty);
        }
        if (includeDetails) {
            builder.addSignal("noe_voice_call_volume", emptyIfNull(voiceCallVolume))
                    .addSignal("noe_notification_volume", emptyIfNull(notificationVolume))
                    .addSignal("noe_system_volume", emptyIfNull(systemVolume))
                    .addSignal(NOE_BATTERY_STATUS, batteryInfo[1])
                    .addSignal("noe_alarm_volume", emptyIfNull(alarmVolume))
                    .addSignal("noe_music_volume", emptyIfNull(musicVolume))
                    .addSignal("noe_ringer_volume", emptyIfNull(ringerVolume))
                    .addSignal(NOE_BRIGHTNESS_LEVEL, emptyIfNull(brightness))
                    .addSignal("noe_headset_attached", emptyIfNull(headsetAttached))
                    .addSignal("noe_battery_stats", emptyIfNull(batteryStats))
                    .addSignal(NOE_CHARGING_STATUS, emptyIfNull(chargingStatus))
                    .addSignal(NOE_USB_FUNCTIONS, usbMode[0])
                    .addSignal(NOE_USB_POWER_ROLE, usbMode[1])
                    .addSignal(NOE_USB_DATA_ROLE, usbMode[2])
                    .addSignal(NOE_IMEI, emptyIfNull(imei))
                    .addSignal(NOE_CELLULAR_RADIO_TYPE, emptyIfNull(cellularRadioType))
                    .addSignal(NOE_CELLULAR_STRENGTH, emptyIfNull(cellularStrength))
                    .addSignal(NOE_CELLULAR_DBM, emptyIfNull(cellularDbm))
                    .addSignal(NOE_WIFI_AVAILABLE, wifiStatus[0])
                    .addSignal(NOE_WIFI_CONNECTED, wifiStatus[1])
                    .addSignal(NOE_WIFI_SPEED, wifiExtras[0])
                    .addSignal(NOE_WIFI_STRENGTH, wifiExtras[1]);
            builder.addBatteryAnomalyApps()
                    .addTelephonyTroubleshooterDiagnosticSignals()
                    .addTelephonyTroubleshooterStatisticsSignals();
        }
        if (context.getResources().getBoolean(android.R.bool.config_sendPackageName)) {
            builder.addSignal("genie-eng:app_pkg_name", "com.google.android.settings.gphone");
        }
        FeatureFactory.getFeatureFactory()
                .getMetricsFeatureProvider()
                .action(
                        SettingsEnums.PAGE_UNKNOWN,
                        SettingsEnums.ACTION_PSD_LOADER,
                        SettingsEnums.PAGE_UNKNOWN,
                        "latency",
                        (int) (System.currentTimeMillis() - startTime));
        return builder.build();
    }

    static long getDeviceAgeInDays(ContentResolver contentResolver) {
        return roundToDays(
                System.currentTimeMillis()
                        - GServicesProxy.getLong(contentResolver, "device_registration_time", -1L));
    }

    private static long roundToDays(long millis) {
        return millis / DateUtils.DAY_IN_MILLIS;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    private static String[] getUsbMode(Context context) {
        UsbBackend usbBackend =
                sUserManager == null
                        ? new UsbBackend(context)
                        : new UsbBackend(context, sUserManager);
        return new String[] {
            String.valueOf(isDesktop(context) ? 0L : usbBackend.getCurrentFunctions()),
            String.valueOf(usbBackend.getPowerRole()),
            String.valueOf(usbBackend.getDataRole())
        };
    }

    private static String[] getCellularStrength(TelephonyManager telephonyManager) {
        List<CellInfo> cellInfos = telephonyManager.getAllCellInfo();
        StringBuilder radioTypes = new StringBuilder();
        StringBuilder levels = new StringBuilder();
        StringBuilder dbms = new StringBuilder();
        if (cellInfos == null) {
            return new String[] {"", "", ""};
        }
        for (int i = 0; i < cellInfos.size(); i++) {
            CellInfo cellInfo = cellInfos.get(i);
            radioTypes.append(cellInfo.getClass().getSimpleName());
            radioTypes.append(',');
            int level;
            int dbm;
            if (cellInfo instanceof CellInfoGsm gsm) {
                CellSignalStrengthGsm signalStrength = gsm.getCellSignalStrength();
                level = signalStrength.getLevel();
                dbm = signalStrength.getDbm();
            } else if (cellInfo instanceof CellInfoCdma cdma) {
                CellSignalStrengthCdma signalStrength = cdma.getCellSignalStrength();
                level = signalStrength.getLevel();
                dbm = signalStrength.getDbm();
            } else if (cellInfo instanceof CellInfoLte lte) {
                CellSignalStrengthLte signalStrength = lte.getCellSignalStrength();
                level = signalStrength.getLevel();
                dbm = signalStrength.getDbm();
            } else if (cellInfo instanceof CellInfoWcdma wcdma) {
                CellSignalStrengthWcdma signalStrength = wcdma.getCellSignalStrength();
                level = signalStrength.getLevel();
                dbm = signalStrength.getDbm();
            } else {
                level = -1;
                dbm = Integer.MIN_VALUE;
            }
            levels.append(level);
            levels.append(',');
            dbms.append(dbm);
            dbms.append(',');
        }
        if (cellInfos.size() > 0) {
            radioTypes.deleteCharAt(radioTypes.length() - 1);
            levels.deleteCharAt(levels.length() - 1);
            dbms.deleteCharAt(dbms.length() - 1);
        }
        return new String[] {radioTypes.toString(), levels.toString(), dbms.toString()};
    }

    private static long roundToMB(long bytes) {
        return Math.round(bytes / 1000000.0);
    }

    protected static String dumpBatteryStats(Context context) {
        if (!GServicesProxy.getBoolean(
                context.getContentResolver(), GSERVICES_PSD_BATTERY_STATS, false)) {
            if (DEBUG) {
                Log.d(TAG, "Not collecting battery_stats, skip.");
            }
            return null;
        }
        File file = null;
        try {
            file = File.createTempFile(BATTERY_STATS_SERVICE, null, context.getFilesDir());
            // Stock leaves the stream open when the dump fails.
            FileOutputStream outputStream = new FileOutputStream(file);
            if (!Debug.dumpService(
                    BATTERY_STATS_SERVICE, outputStream.getFD(), new String[] {"-c"})) {
                if (DEBUG) {
                    Log.d(TAG, "Failed to dump battery stats.");
                }
                return null;
            }
            outputStream.close();
            return readFile(file);
        } catch (IOException e) {
            Log.e(TAG, "IOException while dumping batterystats", e);
            return null;
        } finally {
            if (file != null) {
                file.delete();
            }
        }
    }

    private static String[] readBatteryInfo(Intent batteryIntent, int type) {
        String[] info = {"", "", "", ""};
        info[0] = String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1));
        if (type == TYPE_EXTERNAL || type == TYPE_SUPPORT) {
            info[1] = String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1));
        }
        info[2] = String.valueOf(batteryIntent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1));
        info[3] =
                String.valueOf(batteryIntent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false));
        return info;
    }

    private static String[] readBluetoothInfo(Context context) {
        String[] info = {"", ""};
        BluetoothManager bluetoothManager =
                (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bluetoothManager != null ? bluetoothManager.getAdapter() : null;
        if (adapter != null) {
            int connected = 0;
            for (BluetoothDevice device : adapter.getBondedDevices()) {
                if (device.isConnected()) {
                    connected++;
                }
            }
            info[0] = String.valueOf(connected);
            info[1] = String.valueOf(adapter.isEnabled());
        }
        Log.d(TAG, "Bluetooth: " + info[0]);
        return info;
    }

    private static String readFile(File file) throws IOException {
        return readInputStream(new FileInputStream(file));
    }

    private static String[] readVersionInfo(PackageManager packageManager, String packageName) {
        try {
            PackageInfo packageInfo = packageManager.getPackageInfo(packageName, 0);
            if (packageInfo != null) {
                return new String[] {
                    String.valueOf(packageInfo.versionCode), packageInfo.versionName
                };
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Failed to find package");
        }
        return new String[] {"", ""};
    }

    private static String readInputStream(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder builder = new StringBuilder();
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
                builder.append('\n');
            }
        } finally {
            reader.close();
        }
        return builder.toString();
    }

    /** Returns available and total RAM, in bytes when detailed, else in MB. */
    protected static String[] readRam(Context context, boolean inBytes) {
        ActivityManager activityManager =
                (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager == null) {
            return new String[] {"", ""};
        }
        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memoryInfo);
        long available = memoryInfo.availMem;
        long total = memoryInfo.totalMem;
        if (!inBytes) {
            available = roundToMB(available);
            total = roundToMB(total);
        }
        return new String[] {String.valueOf(available), String.valueOf(total)};
    }

    /** Returns free and total internal storage, in bytes when detailed, else in MB. */
    protected static String[] readStorage(Context context, boolean inBytes) {
        StorageManager storageManager = context.getSystemService(StorageManager.class);
        long free = 0;
        long total = 0;
        if (storageManager != null) {
            for (VolumeInfo volumeInfo : storageManager.getVolumes()) {
                if (volumeInfo.getType() == VolumeInfo.TYPE_PRIVATE
                        && volumeInfo.isMountedReadable()) {
                    free += volumeInfo.getPath().getFreeSpace();
                    total += volumeInfo.getPath().getTotalSpace();
                }
            }
            if (!inBytes) {
                free = roundToMB(free);
                total = roundToMB(total);
            }
        }
        return new String[] {String.valueOf(free), String.valueOf(total)};
    }

    private static String[] getWifiExtras(WifiManager wifiManager) {
        WifiInfo connectionInfo = wifiManager != null ? wifiManager.getConnectionInfo() : null;
        if (connectionInfo == null) {
            return new String[] {"", ""};
        }
        return new String[] {
            String.valueOf(connectionInfo.getLinkSpeed()), String.valueOf(connectionInfo.getRssi())
        };
    }

    /** Returns whether a Wi-Fi network is available and connected, or empty when none. */
    private static String[] getWifiStatus(Context context) {
        ConnectivityManager connectivityManager =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            boolean hasWifi = false;
            boolean available = false;
            boolean connected = false;
            for (Network network : connectivityManager.getAllNetworks()) {
                NetworkInfo networkInfo = connectivityManager.getNetworkInfo(network);
                if (network == null || networkInfo.getType() != ConnectivityManager.TYPE_WIFI) {
                    continue;
                }
                hasWifi = true;
                if (NetworkInfo.State.CONNECTED.equals(networkInfo.getState())) {
                    connected = true;
                }
                if (networkInfo.isAvailable()) {
                    available = true;
                }
            }
            if (hasWifi) {
                return new String[] {String.valueOf(available), String.valueOf(connected)};
            }
        }
        return new String[] {"", ""};
    }

    private static String readWifiSecurityKeyValid(Context context) {
        WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
        List<WifiConfiguration> configuredNetworks =
                wifiManager != null ? wifiManager.getConfiguredNetworks() : null;
        if (configuredNetworks == null) {
            return "";
        }
        for (WifiConfiguration configuration : configuredNetworks) {
            if (configuration.getNetworkSelectionStatus().getNetworkSelectionDisableReason()
                    == WifiConfiguration.NetworkSelectionStatus.DISABLED_AUTHENTICATION_FAILURE) {
                return String.valueOf(false);
            }
        }
        return "";
    }

    private static String readWifiState(Context context) {
        WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
        return wifiManager == null ? "" : String.valueOf(wifiManager.getWifiState());
    }

    private static boolean isDeviceRooted() {
        return isDevOrTestKeys() || hasModifiedSystemProperties() || hasSuperUserBinary();
    }

    private static boolean hasSuperUserBinary() {
        List<String> paths =
                new ArrayList<>(
                        Arrays.asList(
                                "/sbin",
                                "/system/bin",
                                "/system/xbin",
                                "/data/local/xbin",
                                "/data/local/bin",
                                "/system/sd/xbin",
                                "/system/bin/failsafe",
                                "/data/local"));
        paths.addAll(Arrays.asList(System.getenv("PATH").split(":")));
        for (String path : paths) {
            File file = new File(path, "su");
            if (file.exists() && file.canExecute()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDevOrTestKeys() {
        String tags = Build.TAGS;
        return tags != null && (tags.contains("test-keys") || tags.contains("dev-keys"));
    }

    private static boolean hasModifiedSystemProperties() {
        return SystemProperties.get("ro.debuggable").equals("1")
                || SystemProperties.get("ro.secure").equals("0");
    }

    private static boolean isDesktop(Context context) {
        return context.getPackageManager().hasSystemFeature("com.google.desktop.gms");
    }
}
