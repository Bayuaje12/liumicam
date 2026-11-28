# Changelog

## [0.1.0-phase1] - 2026-11-28
### Added
- Initial LUMICAM Android project scaffold (Kotlin, Compose, CameraX, Gradle Kotlin DSL).
- Multi-module structure for core and feature domains.
- Liquid Glass base theme and GlassPanel component.
- Camera permission flow and real CameraX preview screen with front/rear switch.
- Launcher adaptive icon vector fallback and branding assets directory.
- GitHub Actions workflow for debug APK artifact.
- Initial documentation: README, FEATURES, TESTING, DEVELOPMENT, phase report.

### Known Limitations
- Local APK build blocked in current Termux environment (missing Android SDK/Gradle tools).
- AI image generation for branding assets failed due to insufficient OpenCode credits; vector fallback used.
- Most features beyond Phase 1 foundation are placeholders/planned.
