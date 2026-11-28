package com.liumicam.feature.camera

import com.liumicam.feature.camera.model.BurstMode
import com.liumicam.feature.camera.model.canStartBurst
import com.liumicam.feature.camera.model.canUseLongExposure
import com.liumicam.feature.camera.model.clampFocusDistance
import com.liumicam.feature.camera.model.clampIso
import com.liumicam.feature.camera.model.clampShutterNs
import com.liumicam.feature.camera.model.focusPeakingMask
import com.liumicam.feature.camera.model.horizonRollDegrees
import com.liumicam.feature.camera.model.isHorizonLevel
import com.liumicam.feature.camera.model.luminanceHistogram
import com.liumicam.feature.camera.model.nextBurstMode
import com.liumicam.feature.camera.model.supportedWhiteBalanceModes
import com.liumicam.feature.camera.model.validateBurstCount
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3LogicTest {
    @Test
    fun horizonLevelDetection() {
        assertTrue(isHorizonLevel(0f))
        assertTrue(isHorizonLevel(1.2f))
        assertFalse(isHorizonLevel(3f))
    }

    @Test
    fun horizonRollFromAccelerometer() {
        val roll = horizonRollDegrees(0f, 9.8f)
        assertTrue(kotlin.math.abs(roll) < 1f)
    }

    @Test
    fun burstModeCycles() {
        assertEquals(BurstMode.B3, nextBurstMode(BurstMode.OFF))
        assertEquals(BurstMode.B5, nextBurstMode(BurstMode.B3))
        assertEquals(BurstMode.B10, nextBurstMode(BurstMode.B5))
        assertEquals(BurstMode.OFF, nextBurstMode(BurstMode.B10))
    }

    @Test
    fun burstGuards() {
        assertTrue(canStartBurst(isCapturing = false, countdown = null, burstActive = false))
        assertFalse(canStartBurst(isCapturing = true, countdown = null, burstActive = false))
        assertFalse(canStartBurst(isCapturing = false, countdown = 3, burstActive = false))
        assertFalse(canStartBurst(isCapturing = false, countdown = null, burstActive = true))
        assertEquals(10, validateBurstCount(20, 10))
        assertEquals(1, validateBurstCount(0, 10))
    }

    @Test
    fun histogramBins() {
        val bytes = byteArrayOf(0, 10, 127, 255.toByte())
        val hist = luminanceHistogram(bytes, bins = 4)
        assertArrayEquals(intArrayOf(2, 1, 0, 1), hist)
    }

    @Test
    fun focusPeakingThreshold() {
        val w = 3; val h = 3
        // strong horizontal gradient around center: left=0, center=128, right=255
        val luma = intArrayOf(0,128,255, 0,128,255, 0,128,255)
        val mask = focusPeakingMask(luma, w, h, threshold = 50)
        assertTrue(mask[4])
        assertFalse(mask[0])
    }

    @Test
    fun proRangeValidation() {
        assertEquals(100, clampIso(50, 100..3200))
        assertEquals(3200, clampIso(6400, 100..3200))
        assertEquals(1_000_000L, clampShutterNs(500_000L, 1_000_000L..1_000_000_000L))
        assertEquals(5f, clampFocusDistance(10f, 0f..5f), 0.001f)
    }

    @Test
    fun whiteBalanceAndLongExposureFallback() {
        assertEquals(listOf(1, 5, 6), supportedWhiteBalanceModes(listOf(99, 6, 1, 5)))
        assertFalse(canUseLongExposure(false, 1_000_000_000L))
        assertFalse(canUseLongExposure(true, 50_000_000L))
        assertTrue(canUseLongExposure(true, 500_000_000L))
    }
}
