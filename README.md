# LUMICAM

LUMICAM adalah proyek aplikasi kamera Android native (Kotlin + Jetpack Compose + CameraX) dengan identitas visual **3D Liquid Glass Lens**.

> Status: **Phase 1 Foundation (in progress)**. Ini bukan APK rilis final.

## Status Faktual Saat Ini

- **Workspace audit**: selesai.
- **Struktur project Android**: dibuat (multi-module Gradle Kotlin DSL).
- **Branding/icon launcher**: aset vector drawable original dibuat dan diintegrasikan; **AI image generation dicoba tetapi gagal** karena saldo OpenCode credits tidak cukup (lihat laporan fase).
- **UI foundation Liquid Glass**: dasar tema/panel kaca dibuat.
- **Real camera preview (CameraX)**: diimplementasikan pada `feature-camera` dengan permission flow dan switch kamera depan/belakang. **Belum diverifikasi pada perangkat fisik di lingkungan ini**.
- **Build APK lokal**: **BLOCKED** di lingkungan Termux saat ini (tidak ada Android SDK/Gradle/build-tools). Workflow GitHub Actions disediakan untuk build debug APK.

## Teknologi

- Kotlin, Jetpack Compose, Material 3
- CameraX (+ Camera2/interop direncanakan untuk kontrol lanjutan)
- MediaStore (direncanakan fase berikutnya)
- Kotlin Coroutines/Flow
- Gradle Kotlin DSL

## Modul

- `app`
- `core-ui`, `core-camera`, `core-data`
- `feature-camera`, `feature-gallery`, `feature-editor`, `feature-video`, `feature-color`, `feature-signature`, `feature-ai`, `feature-settings`, `feature-vault`

## Build via GitHub Actions

Workflow: `.github/workflows/android-build.yml`

1. Push repo ke GitHub.
2. Jalankan workflow **Android Build** (push/PR/manual).
3. Unduh artifact `lumicam-debug-apk` dari run workflow.
4. Instal APK debug pada perangkat Android yang kompatibel.

## Build Lokal (butuh Android SDK)

Prasyarat: JDK 17+, Android SDK, platform/build-tools, Gradle 8.7+ atau wrapper.

```bash
gradle :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Izin

- `CAMERA` - preview dan pengambilan foto/video.
- `RECORD_AUDIO` - audio video (fase video).
- `READ_MEDIA_IMAGES/VIDEO` - akses media (sesuai kebutuhan).
- `ACCESS_COARSE_LOCATION` - opsional untuk watermark lokasi (hanya jika diaktifkan).

## Batasan & Kejujuran Status

- Belum ada klaim build APK sukses di lingkungan ini.
- Belum ada klaim pengujian perangkat fisik.
- Fitur di luar Phase 1 masih placeholder/direncanakan.
- Jangan hardcode secret/API key; gunakan konfigurasi aman.
