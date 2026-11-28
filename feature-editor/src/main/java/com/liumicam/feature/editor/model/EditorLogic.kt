package com.liumicam.feature.editor.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

fun clampAdjustment(value: Float, min: Float = -1f, max: Float = 1f): Float = value.coerceIn(min, max)
fun clampPositive(value: Float): Float = value.coerceIn(0f, 1f)
fun clampIntensity(value: Int): Int = value.coerceIn(0, 100)

fun rotate90(current: Int): Int = (current + 90) % 360

fun cropRectForAspect(srcW: Int, srcH: Int, aspect: CropAspect): IntArray {
    val ratio = aspect.ratio ?: return intArrayOf(0, 0, srcW, srcH)
    var w = srcW
    var h = (w / ratio).roundToInt()
    if (h > srcH) { h = srcH; w = (h * ratio).roundToInt() }
    val left = ((srcW - w) / 2f).roundToInt().coerceAtLeast(0)
    val top = ((srcH - h) / 2f).roundToInt().coerceAtLeast(0)
    return intArrayOf(left, top, max(1, w), max(1, h))
}

fun exportFileName(timestamp: Long): String = "LUMICAM_EDIT_$timestamp.jpg"

class EditHistory(initial: EditorState = EditorState()) {
    private val undoStack = ArrayDeque<EditorState>()
    private val redoStack = ArrayDeque<EditorState>()
    var current: EditorState = initial
        private set

    fun apply(next: EditorState) {
        if (next == current) return
        undoStack.addLast(current)
        redoStack.clear()
        current = next
    }

    fun undo(): EditorState? {
        val prev = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        current = prev
        return current
    }

    fun redo(): EditorState? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        current = next
        return current
    }

    fun reset() {
        if (current == EditorState()) return
        undoStack.addLast(current)
        redoStack.clear()
        current = EditorState()
    }

    fun canUndo() = undoStack.isNotEmpty()
    fun canRedo() = redoStack.isNotEmpty()
}
