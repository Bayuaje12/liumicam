package com.liumicam.feature.camera.model

enum class FlashMode(val label: String) { OFF("Off"), ON("On"), AUTO("Auto") }
enum class TimerMode(val seconds: Int, val label: String) { OFF(0, "Off"), S3(3, "3s"), S5(5, "5s"), S10(10, "10s") }
enum class CameraMode(val label: String, val enabled: Boolean) {
    PHOTO("PHOTO", true),
    VIDEO("VIDEO", false)
}

data class CameraUiState(
    val lensFacingBack: Boolean = true,
    val flashMode: FlashMode = FlashMode.OFF,
    val hasFlash: Boolean = false,
    val timerMode: TimerMode = TimerMode.OFF,
    val countdown: Int? = null,
    val gridEnabled: Boolean = false,
    val isCapturing: Boolean = false,
    val minZoom: Float = 1f,
    val maxZoom: Float = 1f,
    val currentZoom: Float = 1f,
    val evMin: Int = 0,
    val evMax: Int = 0,
    val evStepFraction: Float = 0f,
    val evIndex: Int = 0,
    val statusMessage: String? = null
)
