# LUMICAM Development

## Architecture
- Native Android, Kotlin, Jetpack Compose, Material 3.
- CameraX for preview/capture/lifecycle; Camera2/Interop planned for advanced controls.
- Multi-module layout to separate UI, camera, data, and features.
- Phase 2 menambah pure logic model (`CameraLogic`) untuk unit testing.

## Modules
- `app`: entry, navigation, manifest.
- `core-ui`: theme, glass components.
- `core-camera`: camera abstractions/utilities (scaffold).
- `core-data`: DataStore/preferences/repositories (scaffold).
- `feature-camera`: camera UI, CameraX binding, capture, flash/timer/grid/focus/EV/zoom.
- `feature-gallery`: LUMI VAULT MediaStore gallery.
- `feature-*` lainnya: scaffold fase berikutnya.

## Phase 4 Notes
- Editor preview is downsampled; export renders at higher resolution.
- Avoid full-bitmap history; history stores state, not bitmaps.
- Original files are never overwritten; exports go to Pictures/LUMICAM/Edited.

## Phase 3 Notes
- Advanced features are capability-gated; unsupported controls must be hidden or clearly marked.
- ImageAnalysis is throttled and should be toggled off when not needed.
- Long exposure must not be faked with blur; only real hardware-supported paths.

## Phase 2 Notes
- Photo capture uses ImageCapture + MediaStore.
- VIDEO mode is intentionally disabled until real recording is implemented.
- Do not claim device-tested features without physical test evidence.

## Local Build
Requires Android SDK and JDK 17+.
```bash
./gradlew :app:assembleDebug
./gradlew :feature-camera:testDebugUnitTest
```

## CI Build
GitHub Actions workflow `.github/workflows/android-build.yml` builds debug APK and uploads artifact `lumicam-debug-apk`.

## Security Notes
- No API keys hardcoded.
- No secret files committed.
- Camera/mic/media/location permissions requested only when needed.
