package com.liumicam.feature.editor

import com.liumicam.feature.editor.model.Adjustments
import com.liumicam.feature.editor.model.CropAspect
import com.liumicam.feature.editor.model.EditHistory
import com.liumicam.feature.editor.model.EditorState
import com.liumicam.feature.editor.model.FilterType
import com.liumicam.feature.editor.model.clampAdjustment
import com.liumicam.feature.editor.model.clampIntensity
import com.liumicam.feature.editor.model.cropRectForAspect
import com.liumicam.feature.editor.model.exportFileName
import com.liumicam.feature.editor.model.rotate90
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorLogicTest {
    @Test fun adjustmentClamp() {
        assertEquals(-1f, clampAdjustment(-2f), 0.001f)
        assertEquals(1f, clampAdjustment(2f), 0.001f)
        assertEquals(0.5f, clampAdjustment(0.5f), 0.001f)
    }

    @Test fun filterIntensityClamp() {
        assertEquals(0, clampIntensity(-1))
        assertEquals(100, clampIntensity(150))
        assertEquals(40, clampIntensity(40))
    }

    @Test fun cropGeometry() {
        assertArrayEquals(intArrayOf(0, 0, 100, 100), cropRectForAspect(100, 100, CropAspect.R1_1))
        val r = cropRectForAspect(1600, 900, CropAspect.R1_1)
        assertEquals(900, r[2]); assertEquals(900, r[3])
    }

    @Test fun rotationAndFlip() {
        assertEquals(90, rotate90(0))
        assertEquals(0, rotate90(270))
        val s = EditorState(flipH = true, flipV = false)
        assertTrue(s.flipH); assertFalse(s.flipV)
    }

    @Test fun undoRedoReset() {
        val h = EditHistory()
        h.apply(h.current.copy(adjustments = Adjustments(brightness = 0.5f)))
        h.apply(h.current.copy(filter = FilterType.MONO))
        assertTrue(h.canUndo())
        h.undo()
        assertEquals(FilterType.NATURAL, h.current.filter)
        assertTrue(h.canRedo())
        h.redo()
        assertEquals(FilterType.MONO, h.current.filter)
        h.reset()
        assertEquals(EditorState(), h.current)
    }

    @Test fun exportName() {
        assertEquals("LUMICAM_EDIT_123.jpg", exportFileName(123))
    }
}
