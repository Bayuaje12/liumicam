package com.liumicam.feature.camera.model

enum class BurstMode(val count: Int, val label: String) { OFF(1, "Off"), B3(3, "3"), B5(5, "5"), B10(10, "10") }
enum class PeakingColor(val argb: Long, val label: String) { GREEN(0xFF7CFF7A, "Green"), RED(0xFFFF6B6B, "Red"), YELLOW(0xFFFFE66B, "Yellow") }
enum class ProMode { AUTO, MANUAL }

data class ProCapabilities(
    val isoRange: IntRange? = null,
    val shutterRangeNs: LongRange? = null,
    val focusRange: ClosedFloatingPointRange<Float>? = null,
    val wbRanges: List<Int> = emptyList(),
    val supportsManualSensor: Boolean = false
)

data class LongExposureCapability(
    val supported: Boolean = false,
    val minNs: Long = 0L,
    val maxNs: Long = 0L
)
