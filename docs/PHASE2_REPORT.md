# PHASE 2 REPORT — CORE CAMERA

Date: 2026-11-28
Status: **IMPLEMENTED (code) / BUILD PENDING CI / DEVICE NOT TESTED**

## Scope
Phase 2 fokus pada Core Camera: photo capture hardening, flash, timer, grid, tap-to-focus, exposure compensation, zoom, gallery integration, dan camera mode foundation.

## Implementasi

| Area | Status | Catatan |
|---|---|---|
| Photo capture (ImageCapture + MediaStore) | IMPLEMENTED | JPEG, nama unik timestamp, folder `Pictures/LUMICAM`, IS_PENDING di Android Q+, toast sukses/gagal |
| Multiple capture guard | IMPLEMENTED | `isCapturing` + `canCapture()` guard; shutter disabled saat capture/countdown aktif |
| Flash control (Off/Auto/On) | IMPLEMENTED | Cycle hanya jika `hasFlashUnit()`; kontrol disembunyikan jika tidak didukung |
| Timer (Off/3/5/10) | IMPLEMENTED | Countdown overlay, cancel by tap shutter/overlay, capture sekali setelah selesai |
| Grid 3x3 | IMPLEMENTED | Overlay preview-only via Canvas; toggle top bar; tidak masuk hasil foto |
| Tap to focus | IMPLEMENTED | `FocusMeteringAction` AF/AE; indikator fokus tampil; hijau hanya saat focus sukses |
| Exposure compensation | IMPLEMENTED | Dibaca dari `ExposureState`; slider tampil hanya jika range didukung; `setExposureCompensationIndex()` |
| Zoom selector + slider | IMPLEMENTED | Range dari `ZoomState`; preset difilter oleh kemampuan kamera; clamp via `clampZoom()` |
| Gallery integration (LUMI VAULT) | IMPLEMENTED | MediaStore query foto/video terbaru, preview, share Sharesheet, delete dengan konfirmasi, empty state, permission runtime |
| Camera mode foundation | IMPLEMENTED (partial) | PHOTO aktif; VIDEO ditampilkan sebagai disabled "VIDEO · SOON" (tidak aktif/tidak klaim recording) |

## File Diubah/Ditambah
- `feature-camera/src/main/java/com/liumicam/feature/camera/CameraScreen.kt` - refactor besar UI/controls CameraX
- `feature-camera/src/main/java/com/liumicam/feature/camera/model/CameraModels.kt` - model state/mode
- `feature-camera/src/main/java/com/liumicam/feature/camera/model/CameraLogic.kt` - pure logic untuk test
- `feature-camera/src/test/java/com/liumicam/feature/camera/CameraLogicTest.kt` - unit tests
- `feature-camera/build.gradle.kts` - test deps
- `feature-gallery/src/main/java/com/liumicam/feature/gallery/GalleryScreen.kt` - galeri MediaStore nyata
- `feature-gallery/build.gradle.kts` - Coil/activity-compose deps
- `app/src/main/java/com/liumicam/app/navigation/LumicamNavHost.kt` - gallery route ke GalleryScreen
- `gradle/libs.versions.toml` - Coil dependency
- docs: `FEATURES.md`, `TESTING.md`, `CHANGELOG.md`, `DEVELOPMENT.md`, `docs/PHASE2_REPORT.md`

## Pengujian
- Unit tests ditambahkan: flash capability/cycle, timer cycle, zoom clamp/presets, EV clamp/format, capture guard.
- Eksekusi lokal: **NOT RUN** (Android SDK/Gradle tidak tersedia di Termux).
- CI build: **PENDING** (akan dijalankan setelah push).
- Device camera test: **NOT TESTED**.

## Keterbatasan
- Tidak ada verifikasi fisik kamera/flash/focus/EV pada perangkat nyata.
- Gallery thumbnail memakai Coil; performa pada perangkat low-end perlu uji fisik.
- Video recording belum diimplementasikan; mode VIDEO sengaja non-aktif.
- Tidak ada DataStore persistence untuk grid/timer/flash preferences (dapat ditambah fase berikutnya).
