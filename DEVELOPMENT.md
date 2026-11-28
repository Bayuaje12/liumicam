# LUMICAM Development

## Architecture
- Native Android, Kotlin, Jetpack Compose, Material 3.
- CameraX for camera preview/lifecycle; Camera2/Interop planned for advanced controls.
- Multi-module layout to separate UI, camera, data, and features.

## Modules
- `app`: app entry, navigation, manifest.
- `core-ui`: theme, reusable glass components.
- `core-camera`: camera abstractions/utilities (Phase 1 scaffold).
- `core-data`: DataStore/preferences/repositories (scaffold).
- `feature-*`: feature screens.

## Phase Strategy
Follow master prompt phases. Do not mark features complete without verification.

## Local Build
Requires Android SDK and JDK 17+.
```bash
./gradlew :app:assembleDebug
```

## CI Build
GitHub Actions workflow `.github/workflows/android-build.yml` builds debug APK and uploads artifact.

## Security Notes
- No API keys hardcoded.
- No secret files committed.
- Location/mic permissions requested only for relevant features.
