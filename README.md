# SettingsGoogle

Source-built Google Settings on top of AOSP Settings (`Settings-core`).
It replaces the stock `system_ext` prebuilt and overrides AOSP `Settings`.

Tree path: `vendor/unbundled_google/packages/SettingsGoogle`

## Modules

| Module | Type | Description |
|---|---|---|
| `SettingsGoogle` | app | Pixel Settings |
| `SettingsGoogleFutureFaceEnroll` | app | Face enrollment (`future/biometrics/FaceEnroll`) |
| `SettingsGoogle-core` | library | `com.google.android.settings` code and Google-added resources |
| `SettingsGoogle-Dawn` | library | Commute (home and work) onboarding, own R package |
| `SettingsGoogle-SimpleMode` | library | Simple View, own R package |
| `SettingsGoogle-Emoney` | library | E-money entry in the reset dashboard |
| `SettingsGoogle-GeneralAccess` | library | Application class and feature factory |
| `SettingsGoogle-HardwareInfo` | library | Hardware info feature provider |
| `SettingsGoogle-RobustOpenCloseDetection` | library | Robust open/close detection preference |
| `SettingsGoogle-Troubleshooting` | library | Wi-Fi screens for Pixel Troubleshooting, own R package |
| `BiometricsCommonLib` | library | Shared fingerprint settings code |
| `UDFPSLib`, `UsUDFPSLib`, `SFPSLib` | library | Optical UDFPS, ultrasonic UDFPS and side fingerprint |
| `PixelDisplaySettingsLib` | library | Pixel display settings (`libs/`) |
| `SettingsGoogle-featureavailability-proto-lite` | library | Feature availability gRPC client |

## Layout

```
Android.bp              SettingsGoogle-core, SettingsGoogle
AndroidManifest*.xml
src/ res/ res-product/  Google code and Google-added resources only
proto/                  wakelock stats, power monitor, feature availability
Dawn/ SimpleMode/ Emoney/ GeneralAccess/ HardwareInfo/ RobustOpenCloseDetection/
Troubleshooting/
future/biometrics/      BiometricsLib (fingerprint) and FaceEnroll
libs/                   PixelDisplaySettingsLib
overlay/no-rro/         overrides of AOSP Settings resources
```

## Product integration

Nothing here adds itself to a product. The platform source is expected to
do the wiring in its product makefiles:

```make
PRODUCT_PACKAGES += SettingsGoogle
PRODUCT_PACKAGES += SettingsGoogleFutureFaceEnroll    # only on devices with face unlock

PRODUCT_PACKAGE_OVERLAYS += vendor/unbundled_google/packages/SettingsGoogle/overlay/no-rro
PRODUCT_ENFORCE_RRO_EXCLUDED_OVERLAYS += vendor/unbundled_google/packages/SettingsGoogle/overlay/no-rro

# Optional: link only the device's fingerprint library, as stock does.
# udfps, usudfps or sfps; unset links all three.
$(call soong_config_set,settings_google,fingerprint_sensor,udfps)
```

- `overlay/no-rro` must stay a static overlay. It mirrors the AOSP paths of
  Settings' `res`, `res-export` and `res-product`.
- The platform also provides the privapp permissions file, for example the
  device's stock `privapp-permissions-google-se.xml`.
- Some features still come from the stock product/vendor RROs and Pixel
  sysconfig features.
