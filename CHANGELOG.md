# Changelog

## [0.4.0-phase4] - 2026-11-28
### Added
- LUMI EDIT basic editor: open from gallery, zoom/pan preview, adjustments, filters with intensity, crop aspect/rotate/flip, before/after, undo/redo/reset, export to `Pictures/LUMICAM/Edited`.
- `EditorLogicTest` and `docs/PHASE4_REPORT.md`.
- CI runs feature-editor unit tests.

### Known Limitations
- Interactive crop/perspective correction not complete.
- Pixel-processing effects can be slow on large photos.
- EXIF preservation/exit-confirmation incomplete.


## [0.3.0-phase3] - 2026-11-28
### Added
- Horizon level overlay using device sensors (lifecycle-aware).
- Focus peaking basic overlay from ImageAnalysis (toggle, preview-only).
- Burst mode 3/5/10 sequential ImageCapture (no duplication).
- Live luminance histogram overlay (throttled, toggle).
- Pro panel with Camera2 Interop capability-gated ISO/shutter/focus/WB controls and Auto reset.
- Phase 3 pure logic tests and `docs/PHASE3_REPORT.md`.

### Known Limitations
- Long exposure dedicated capture mode not fully implemented; no fake blur.
- Pro/manual features hardware dependent.
- Focus peaking/histogram need device performance tuning.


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
