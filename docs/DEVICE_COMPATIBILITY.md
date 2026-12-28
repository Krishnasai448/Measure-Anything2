# Device Compatibility Guide — MeasureAnything

## Runtime Verification
MeasureAnything **never** assumes a device supports ARCore. It marks `com.google.ar.core` as `optional` in `AndroidManifest.xml` so any Android device can safely install the app and view its live capability report on the **Device Compatibility** screen.

Checks performed at runtime by `DeviceCapabilityManager`:
- `ArCoreApk.getInstance().checkAvailability(context)`
- Installed version of `com.google.ar.core` (Google Play Services for AR)
- Rear camera hardware feature & `CAMERA` runtime permission
- OpenGL ES version
- `session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)`

## Motorola Edge 50 Pro Notes
- Supports Google Play Services for AR (verify current installation via the Play Store or the in-app **Check Again** button).
- If Depth API is reported as **Available (Enhanced)**, ARCore Depth points are prioritized for hit-testing with automatic plane fallback.
- If Depth API is **Plane Fallback Active**, standard horizontal and vertical ARCore plane detection is used seamlessly.

## Behavior on Unsupported Devices
- App **does not crash**.
- AR camera screens show an honest fallback screen explaining why live AR measuring is unavailable.
- **Unit Converter**, **Measurement History**, **Measurement Details**, **Settings**, and **Help & Calibration Guide** remain fully functional offline.

## Known Physical & Surface Limitations
- **Reflective surfaces** (mirrors, glass, chrome) disrupt depth and visual tracking.
- **Low-light environments** lower confidence warnings and increase drift.
- **Plain, featureless walls or dark matte floors** slow plane detection.
- **Large vertical heights** can accumulate drift if the camera tilts significantly sideways; the app explicitly warns when lateral drift exceeds threshold.
