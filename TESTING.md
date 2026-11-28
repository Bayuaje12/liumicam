# LUMICAM Testing

## Environment Tested (this session)
- Workspace: Termux Android aarch64, `/data/data/com.termux/files/home/liumicam`
- Java: OpenJDK 25.0.5.1
- Android SDK/Gradle: **NOT AVAILABLE** locally

## Verification Status
| Test | Status | Evidence / Note |
|---|---|---|
| Workspace audit | PASS | Manual inspection |
| Project files created | PASS | Files present in repo |
| Kotlin/Gradle syntax sanity | NOT VERIFIED | No local Android SDK/Gradle build |
| Debug APK build | BLOCKED | Missing Android SDK/build-tools in Termux; use GitHub Actions |
| Camera preview on physical device | NOT TESTED | No device test run from this environment |
| Permission flow on physical device | NOT TESTED | No device test run |
| Unit tests | NOT RUN | Build environment unavailable |

## How to Verify
1. Run GitHub Actions `Android Build`.
2. Download `lumicam-debug-apk` artifact.
3. Install on Android 12+ compatible device.
4. Grant camera permission and confirm live preview.
5. Switch front/rear camera and confirm preview rebinds.
