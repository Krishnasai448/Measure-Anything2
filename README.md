# MeasureAnything — Native Android AR Measuring App

**MeasureAnything** is an offline-first, privacy-focused native Android AR measuring application built with **Kotlin**, **Jetpack Compose**, **Google ARCore**, **Room**, and **DataStore**.

- **Application ID:** `com.measureanything.app`
- **Minimum Android:** Android 7.0+ (API 24); full target device testing aimed at Android 8.0+ (including Motorola Edge 50 Pro)
- **Cost / Cloud:** Free-first, 100% offline core features, no account, no ads, no cloud uploads

> **Accuracy Note:** Camera-based AR measurements are practical estimates for everyday reference, not certified surveying measurements.

---

## Features Implemented

1. **Quick Measure** — Live ARCore camera preview, plane detection, depth-assisted hit testing with plane fallback, 3D anchored points, live rubber-band preview, floating distance pills, undo/redo/clear, capture, save.
2. **Object Dimensions** — Guided 6-point workflow: Length (`L1→L2`), Width (`W1→W2`), vertical Height (`H1→H2`), footprint area, and estimated volume.
3. **Height Measure** — Ground reference point → vertical gravity-aligned Y displacement with lateral drift warning.
4. **Room Measurement** — Corner-by-corner wall scanning, live wall lengths, perimeter, Close Loop polygon area, and optional ceiling height for approximate wall surface area.
5. **Area Calculator** — Multi-point polygon area using Newell best-fit plane projection + Shoelace formula with strict duplicate, collinearity, and self-intersection rejection (`m²`, `ft²`, `cm²`).
6. **Unit Converter** — Instant conversion across `m`, `cm`, `mm`, `in`, `ft`, `yd` and `m²`, `ft²`, `cm²` with swap, copy, and reference table.
7. **Measurement History & Details** — Local Room database with search, mode filters, live unit conversion on saved items, screenshot viewer, rename/notes edit, share via `FileProvider`, and delete.
8. **Screenshot Capture & Sharing** — Captures the live `GLSurfaceView` via `PixelCopy`, composites crisp vector measurement overlays, saves to app-specific storage (and `Pictures/MeasureAnything` on Android 10+ with zero storage permissions).
9. **ARCore Compatibility Check** — Real runtime check of ARCore support, Google Play Services for AR version, camera permission, OpenGL ES version, and Depth API support.
10. **Settings, Onboarding & Calibration Help** — Theme (Dark/Light/System), default units, plane grid toggle, confidence warnings, haptics, surface limitations, and offline privacy controls.

---

## Build an APK Without Android Studio (GitHub Actions)

### Step 1: Create a Free GitHub Repository
1. Sign in at [github.com](https://github.com) and click **New repository**.
2. Name it `MeasureAnything`, choose **Public** or **Private**, and click **Create repository**.

### Step 2: Upload or Push the Source Code
Option A (Git CLI):
```bash
git init
git add .
git commit -m "Initial MeasureAnything Android app"
git branch -M main
git remote add origin https://github.com/<YOUR_USERNAME>/MeasureAnything.git
git push -u origin main
```
Option B (Browser): Use **uploading an existing file** on GitHub and make sure the `.github/workflows/` folder is included.

### Step 3: Run GitHub Actions
1. Open the **Actions** tab in your repository.
2. Select **Android Debug APK Build**.
3. If it didn't start automatically, click **Run workflow → Run workflow**.
4. Wait for unit tests, lint, and debug APK compilation to turn green.

### Step 4: Download the APK
1. Click the completed workflow run.
2. Under **Artifacts**, download **MeasureAnything-debug-apk** (contains `MeasureAnything-debug.apk`).
3. Unzip it on your phone or computer.

### Step 5: Install on Motorola Edge 50 Pro
1. Transfer `MeasureAnything-debug.apk` to your Motorola Edge 50 Pro.
2. Tap the APK file and allow **Install unknown apps** for your file manager/browser if prompted.
3. Ensure **Google Play Services for AR** is installed/updated from the Google Play Store.

### Step 6: Test ARCore Compatibility & Measuring
1. Launch **MeasureAnything** and complete Onboarding.
2. Review the **ARCore Compatibility Check** screen:
   - Grant Camera permission.
   - Verify **Supported & Installed** and whether **Depth API** is enabled or using Plane Fallback.
3. Open **Quick Measure** in a well-lit room, pan slowly until the cyan grid locks, and tap **+** twice on a known object (e.g. a 30 cm ruler or table edge).
4. Compare the displayed reading against a physical tape measure.

### Signed Release Builds (Optional)
Never commit keystores or passwords. In GitHub → **Settings → Secrets and variables → Actions**, add:
- `RELEASE_KEYSTORE_BASE64`: base64-encoded `.jks` keystore (`keyAlias = "upload"`)
- `RELEASE_STORE_PASSWORD`: keystore password
- `RELEASE_KEY_PASSWORD`: key password

Then trigger **Android Release APK Build** from the Actions tab (or push a tag like `v1.0.0`).
