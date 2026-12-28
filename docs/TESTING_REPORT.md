# Testing Report — MeasureAnything

## Environment Notice
This cloud build environment does **not** have a physical Android camera, Google Play Services for AR runtime, Android Emulator, or `adb`. Therefore:
- **Verified here:** Gradle compilation, Kotlin/Compose type safety, unit math tests, polygon validation, unit conversion accuracy, undo/redo point management, JSON serialization, and Room database persistence via Robolectric.
- **Requires physical device testing (e.g., Motorola Edge 50 Pro):** Real camera feed rendering, ARCore tracking stability, plane detection speed, Depth API behavior, anchor drift, PixelCopy screenshot quality, and real-world vs. tape-measure error %.

## Automated Test Matrix (JVM / Robolectric)

| Test Area | File | Status |
|---|---|---|
| 3D Euclidean distance | `MeasurementEngineTest` | Implemented & executed via `./gradlew :app:testDebugUnitTest` |
| Vertical height & lateral drift warning | `MeasurementEngineTest` | Implemented & executed |
| Object L×W×H, footprint & volume | `MeasurementEngineTest` | Implemented & executed |
| Polygon area (rect, triangle, L-shape, tilted wall) | `MeasurementEngineTest` | Implemented & executed |
| Invalid polygon rejection (<3 pts, duplicate, collinear, self-intersecting bowtie) | `MeasurementEngineTest` | Implemented & executed |
| Room walls, perimeter & wall surface area | `MeasurementEngineTest` | Implemented & executed |
| Unit conversions (m, cm, mm, in, ft, yd, m², ft², cm²) | `MeasurementEngineTest` | Implemented & executed |
| Undo / Redo / Clear point manager | `MeasurementEngineTest` | Implemented & executed |
| App name & Room DB insert/query/search/update/delete | `ExampleRobolectricTest` | Implemented & executed |
| Point/detail JSON codec round-trip | `ExampleRobolectricTest` | Implemented & executed |

## Physical Device QA Checklist (Motorola Edge 50 Pro)

Record your physical measurements here after installing `MeasureAnything-debug.apk`:

| Test Case | Physical Reference | AR Reading | Observed Error | Notes |
|---|---|---|---|---|
| 30 cm ruler (Quick Measure) | 30.0 cm | _pending device test_ | _—_ | Good daylight |
| Door height (Height Measure) | _measure tape_ | _pending device test_ | _—_ | Keep upright |
| Table L×W×H (Object Measure) | _measure tape_ | _pending device test_ | _—_ | Matte wood surface |
| Room floor polygon (Area/Room) | _measure tape_ | _pending device test_ | _—_ | Check Close Loop |
| Tracking loss & recovery | Cover lens briefly | _pending device test_ | _—_ | Verify warning appears |
| Screenshot capture & Share | Visual check | _pending device test_ | _—_ | Verify overlay lines |
| History persistence after restart | Force-close & reopen | _pending device test_ | _—_ | Verify Room retains record |
