# Changelog

## [0.2.0-phase2] - 2026-11-28
### Added
- Flash control (Off/Auto/On) dengan deteksi `hasFlashUnit()`.
- Timer capture Off/3/5/10 dengan countdown overlay dan cancel.
- Grid 3x3 preview overlay toggle.
- Tap-to-focus dengan FocusMeteringAction dan indikator sukses/gagal.
- Exposure compensation slider berdasarkan ExposureState.
- Zoom slider + preset berbasis ZoomState min/max.
- Real photo capture hardening: MediaStore JPEG, Pictures/LUMICAM, IS_PENDING, guard multiple capture.
- Camera mode foundation: PHOTO aktif, VIDEO disabled "SOON".
- LUMI VAULT gallery: MediaStore foto/video terbaru, preview, share, delete confirm, empty state.
- Unit tests untuk CameraLogic (flash/timer/zoom/EV/capture guard).
- `docs/PHASE2_REPORT.md`.

### Changed
- Refactor `CameraScreen` ke UI/controls Phase 2 tanpa menghapus CameraX preview/capture nyata.
- Nav gallery menggunakan `GalleryScreen` nyata.

### Known Limitations
- Device testing belum dilakukan.
- Video recording belum diimplementasikan.
- Settings/DataStore persistence belum diimplementasikan.

## [0.1.0-phase1] - 2026-11-28
### Added
- Initial LUMICAM Android project scaffold (Kotlin, Compose, CameraX, Gradle Kotlin DSL).
- Multi-module structure for core and feature domains.
- Liquid Glass base theme and GlassPanel component.
- Camera permission flow and real CameraX preview screen with front/rear switch.
- Launcher adaptive icon vector fallback and branding assets directory.
- GitHub Actions workflow for debug APK artifact.
- Initial documentation.
