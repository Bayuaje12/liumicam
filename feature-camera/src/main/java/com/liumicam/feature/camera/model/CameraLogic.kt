package com.liumicam.feature.camera.model

fun nextFlashMode(current: FlashMode, hasFlash: Boolean): FlashMode {
    if (!hasFlash) return FlashMode.OFF
    return when (current) {
        FlashMode.OFF -> FlashMode.AUTO
        FlashMode.AUTO -> FlashMode.ON
        FlashMode.ON -> FlashMode.OFF
    }
}

// CameraX ImageCapture flash mode constants: OFF=2, ON=1, AUTO=0
fun imageCaptureFlashMode(mode: FlashMode): Int = when (mode) {
    FlashMode.OFF -> 2
    FlashMode.ON -> 1
    FlashMode.AUTO -> 0
}

fun nextTimerMode(current: TimerMode): TimerMode = when (current) {
    TimerMode.OFF -> TimerMode.S3
    TimerMode.S3 -> TimerMode.S5
    TimerMode.S5 -> TimerMode.S10
    TimerMode.S10 -> TimerMode.OFF
}

fun clampZoom(value: Float, min: Float, max: Float): Float = value.coerceIn(min, max)

fun zoomPresets(minZoom: Float, maxZoom: Float): List<Float> {
    val candidates = listOf(0.6f, 1.0f, 2.0f, 3.0f)
    return candidates.filter { it >= minZoom - 0.01f && it <= maxZoom + 0.01f }.distinct()
}

fun clampEv(index: Int, min: Int, max: Int): Int = index.coerceIn(min, max)

fun canCapture(isCapturing: Boolean, countdown: Int?): Boolean = !isCapturing && countdown == null

fun formatEv(index: Int, stepFraction: Float): String {
    val ev = index * stepFraction
    return if (ev > 0f) String.format("+%.1f EV", ev) else String.format("%.1f EV", ev)
}
