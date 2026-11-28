# LUMICAM Testing

## Environment
- Workspace: Termux Android aarch64, `/data/data/com.termux/files/home/liumicam`
- Java: OpenJDK 25.0.5.1
- Android SDK/Gradle lokal: **NOT AVAILABLE**

## Automated / Static Verification
| Test | Status | Evidence / Note |
|---|---|---|
| Workspace audit | PASS | Manual inspection |
| Kotlin/Gradle syntax sanity lokal | NOT RUN | No local Android SDK/Gradle |
| Feature-camera JVM unit tests | ADDED / NOT RUN LOCALLY | `CameraLogicTest` ditambahkan; butuh CI/SDK env |
| Debug APK build (CI) | PENDING | Akan diverifikasi setelah push Phase 2 |

## Unit Test Coverage Added (Phase 2)
- `CameraLogicTest`: flash cycle/capability mapping, timer cycle, zoom clamp/presets, EV clamp/format, capture guard.

## Phase 3 Unit Tests (CI)
- `Phase3LogicTest`: horizon roll/level, burst cycle/guards, histogram, focus peaking threshold, ISO/shutter/focus clamp, WB filter, long exposure capability fallback.

## Phase 4 Unit Tests (CI)
- `EditorLogicTest`: clamp, filter intensity, crop geometry, rotate/flip, undo/redo/reset, export name.

## Device Tests (NOT TESTED)
| Test | Status | Notes |
|---|---|---|
| Camera preview fisik | NOT TESTED | Butuh perangkat Android |
| Photo capture ke MediaStore | NOT TESTED | Verifikasi file di Pictures/LUMICAM |
| Flash Auto/On/Off | NOT TESTED | Bergantung hardware flash |
| Timer 3/5/10 + cancel | NOT TESTED | |
| Grid 3x3 overlay | NOT TESTED | Pastikan tidak masuk foto |
| Tap to focus indicator | NOT TESTED | |
| Exposure compensation | NOT TESTED | Bergantung dukungan kamera |
| Zoom preset/slider | NOT TESTED | |
| Gallery read/share/delete | NOT TESTED | Perlu permission dan media nyata |

## Cara Verifikasi
1. Push ke GitHub, jalankan workflow **Android Build**.
2. Unduh artifact `lumicam-debug-apk`.
3. Instal di perangkat Android fisik.
4. Uji checklist device tests di atas.
