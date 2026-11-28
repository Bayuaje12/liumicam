package com.liumicam.feature.camera

import com.liumicam.feature.camera.model.FlashMode
import com.liumicam.feature.camera.model.TimerMode
import com.liumicam.feature.camera.model.canCapture
import com.liumicam.feature.camera.model.clampEv
import com.liumicam.feature.camera.model.clampZoom
import com.liumicam.feature.camera.model.formatEv
import com.liumicam.feature.camera.model.imageCaptureFlashMode
import com.liumicam.feature.camera.model.nextFlashMode
import com.liumicam.feature.camera.model.nextTimerMode
import com.liumicam.feature.camera.model.zoomPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLogicTest {
    @Test
    fun flashCyclesWhenSupported() {
        assertEquals(FlashMode.AUTO, nextFlashMode(FlashMode.OFF, hasFlash = true))
        assertEquals(FlashMode.ON, nextFlashMode(FlashMode.AUTO, hasFlash = true))
        assertEquals(FlashMode.OFF, nextFlashMode(FlashMode.ON, hasFlash = true))
    }

    @Test
    fun flashDisabledWhenUnsupported() {
        assertEquals(FlashMode.OFF, nextFlashMode(FlashMode.ON, hasFlash = false))
    }

    @Test
    fun flashModeMapsToCameraXConstants() {
        assertEquals(2, imageCaptureFlashMode(FlashMode.OFF))
        assertEquals(1, imageCaptureFlashMode(FlashMode.ON))
        assertEquals(0, imageCaptureFlashMode(FlashMode.AUTO))
    }

    @Test
    fun timerCycles() {
        assertEquals(TimerMode.S3, nextTimerMode(TimerMode.OFF))
        assertEquals(TimerMode.S5, nextTimerMode(TimerMode.S3))
        assertEquals(TimerMode.S10, nextTimerMode(TimerMode.S5))
        assertEquals(TimerMode.OFF, nextTimerMode(TimerMode.S10))
    }

    @Test
    fun zoomClampedToCameraRange() {
        assertEquals(1.0f, clampZoom(0.5f, 1f, 8f), 0.001f)
        assertEquals(8.0f, clampZoom(10f, 1f, 8f), 0.001f)
        assertEquals(2.5f, clampZoom(2.5f, 1f, 8f), 0.001f)
    }

    @Test
    fun zoomPresetsRespectCapabilities() {
        assertEquals(listOf(1.0f, 2.0f), zoomPresets(1f, 2.5f))
        assertEquals(listOf(0.6f, 1.0f, 2.0f, 3.0f), zoomPresets(0.6f, 4f))
    }

    @Test
    fun exposureClamped() {
        assertEquals(-2, clampEv(-5, -2, 2))
        assertEquals(2, clampEv(5, -2, 2))
        assertEquals(1, clampEv(1, -2, 2))
    }

    @Test
    fun exposureFormatting() {
        assertEquals("0.0 EV", formatEv(0, 0.5f))
        assertEquals("+1.0 EV", formatEv(2, 0.5f))
        assertEquals("-0.5 EV", formatEv(-1, 0.5f))
    }

    @Test
    fun captureGuardPreventsDoubleCapture() {
        assertTrue(canCapture(isCapturing = false, countdown = null))
        assertFalse(canCapture(isCapturing = true, countdown = null))
        assertFalse(canCapture(isCapturing = false, countdown = 3))
    }
}
