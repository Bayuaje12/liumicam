# LUMICAM Features Status

Status legend: IMPLEMENTED (code) / BUILD VERIFIED / UNIT TESTED / DEVICE TESTED / NOT TESTED / HARDWARE UNSUPPORTED / BLOCKED / NOT IMPLEMENTED

## Phase 1 - Foundation
| Area | Status | Notes |
|---|---|---|
| Workspace audit | IMPLEMENTED | `docs/PHASE1_REPORT.md` |
| Android project structure | BUILD VERIFIED | CI debug APK hijau pada run Phase 1/Refinement |
| Branding identity (3D Liquid Glass Lens) | PARTIAL | Vector fallback original; AI image generation gagal karena kredit |
| Launcher/adaptive icon | IMPLEMENTED (vector fallback) | Belum device-tested di semua launcher |
| Liquid Glass UI foundation | IMPLEMENTED | Tema + GlassPanel gradient/border/refleksi ringan |
| Navigation shell | IMPLEMENTED | Camera, Gallery, Settings placeholder |
| Camera permission flow | IMPLEMENTED | Belum device-tested |
| Real camera preview (CameraX) | IMPLEMENTED | Belum device-tested |
| Front/rear switch | IMPLEMENTED | Bergantung dukungan perangkat; belum device-tested |

## Phase 2 - Core Camera
| Area | Status | Notes |
|---|---|---|
| Photo capture (ImageCapture) | IMPLEMENTED | Real capture, bukan simulasi; belum device-tested |
| MediaStore save JPEG | IMPLEMENTED | `Pictures/LUMICAM`, nama unik timestamp, IS_PENDING Android Q+ |
| Capture error handling/status | IMPLEMENTED | Toast sukses/gagal; belum device-tested |
| Multiple capture guard | IMPLEMENTED / UNIT TESTED (logic) | `canCapture()` + UI state guard |
| Flash Off/Auto/On | IMPLEMENTED / UNIT TESTED (logic) | Disembunyikan jika `hasFlashUnit()` false |
| Timer Off/3/5/10 | IMPLEMENTED / UNIT TESTED (logic) | Countdown, cancel, single capture after countdown |
| Grid 3x3 overlay | IMPLEMENTED | Preview-only, tidak masuk foto |
| Tap to focus | IMPLEMENTED | FocusMeteringAction AF/AE; indikator sukses hanya saat sukses |
| Exposure compensation | IMPLEMENTED / UNIT TESTED (logic) | Slider hanya jika EV range didukung |
| Zoom presets + slider | IMPLEMENTED / UNIT TESTED (logic) | Berdasarkan ZoomState min/max; clamp |
| Gallery (LUMI VAULT) | IMPLEMENTED | MediaStore foto/video terbaru, preview, share, delete confirm, empty state |
| Camera mode foundation | PARTIAL | PHOTO aktif; VIDEO disabled "SOON" (belum recording) |

## Not Implemented (Phase 3+)
- Video recording, slow motion, timelapse, stabilization.
- Portrait, Night, Pro, Cinematic real implementations.
- LUMI EDIT, filters, AI object eraser.
- LUMI COLOR, LUMI SIGNATURE.
- LUMI AI, full LUMI VAULT, settings persistence/DataStore.
