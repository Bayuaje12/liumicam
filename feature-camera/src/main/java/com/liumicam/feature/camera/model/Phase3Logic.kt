package com.liumicam.feature.camera.model

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

fun horizonRollDegrees(ax: Float, ay: Float): Float {
    // Roll from accelerometer: 0 when level, positive/negative when tilted.
    val deg = Math.toDegrees(atan2(ax.toDouble(), ay.toDouble())).toFloat() - 90f
    val normalized = ((deg + 180f) % 360f) - 180f
    return if (normalized > 180f) normalized - 360f else normalized
}

fun isHorizonLevel(rollDegrees: Float, threshold: Float = 1.5f): Boolean = abs(rollDegrees) <= threshold

fun nextBurstMode(current: BurstMode): BurstMode = when (current) {
    BurstMode.OFF -> BurstMode.B3
    BurstMode.B3 -> BurstMode.B5
    BurstMode.B5 -> BurstMode.B10
    BurstMode.B10 -> BurstMode.OFF
}

fun canStartBurst(isCapturing: Boolean, countdown: Int?, burstActive: Boolean): Boolean =
    !isCapturing && countdown == null && !burstActive

fun validateBurstCount(count: Int, max: Int = 10): Int = count.coerceIn(1, max)

fun luminanceHistogram(yBytes: ByteArray, bins: Int = 64): IntArray {
    val hist = IntArray(bins)
    if (yBytes.isEmpty()) return hist
    for (b in yBytes) {
        val y = b.toInt() and 0xFF
        val bin = ((y * bins) / 256).coerceIn(0, bins - 1)
        hist[bin]++
    }
    return hist
}

fun focusPeakingMask(luma: IntArray, width: Int, height: Int, threshold: Int): BooleanArray {
    val out = BooleanArray(width * height)
    if (width < 3 || height < 3) return out
    for (y in 1 until height - 1) {
        for (x in 1 until width - 1) {
            val i = y * width + x
            val gx = abs(luma[i - 1] - luma[i + 1])
            val gy = abs(luma[i - width] - luma[i + width])
            out[i] = (gx + gy) > threshold
        }
    }
    return out
}

fun clampIso(value: Int, range: IntRange): Int = value.coerceIn(range.first, range.last)
fun clampShutterNs(value: Long, range: LongRange): Long = value.coerceIn(range.first, range.last)
fun clampFocusDistance(value: Float, range: ClosedFloatingPointRange<Float>): Float = value.coerceIn(range.start, range.endInclusive)

fun supportedWhiteBalanceModes(available: List<Int>): List<Int> {
    val allowed = setOf(1, 2, 3, 4, 5, 6, 8) // AUTO, INCANDESCENT, FLUORESCENT, WARM_FLUORESCENT, DAYLIGHT, CLOUDY, SHADE
    return available.filter { it in allowed }.sorted()
}

fun canUseLongExposure(supportsManualSensor: Boolean, maxExposureNs: Long): Boolean =
    supportsManualSensor && maxExposureNs > 100_000_000L // > 1/10s as practical threshold
