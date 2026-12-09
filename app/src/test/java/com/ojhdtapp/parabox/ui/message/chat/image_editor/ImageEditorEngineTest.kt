package com.ojhdtapp.parabox.ui.message.chat.image_editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageEditorEngineTest {

    @Test
    fun rotatedToSource_and_sourceToRotated_areInversesForAllQuarterTurns() {
        val sample = NormalizedPoint(0.25f, 0.7f)
        for (turns in 0..3) {
            val rotated = ImageEditorMath.sourceToRotated(sample, turns)
            val roundTrip = ImageEditorMath.rotatedToSource(rotated, turns)
            assertEquals("x mismatch for turns=$turns", sample.x, roundTrip.x, 1e-5f)
            assertEquals("y mismatch for turns=$turns", sample.y, roundTrip.y, 1e-5f)
        }
    }

    @Test
    fun rotateCropRect_fourClockwiseStepsReturnToOriginal() {
        val initial = NormalizedRect(0.1f, 0.2f, 0.7f, 0.85f)
        var current = initial
        repeat(4) {
            current = ImageEditorMath.rotateCropRect(current, 1)
        }
        assertEquals(initial.left, current.left, 1e-5f)
        assertEquals(initial.top, current.top, 1e-5f)
        assertEquals(initial.right, current.right, 1e-5f)
        assertEquals(initial.bottom, current.bottom, 1e-5f)
    }

    @Test
    fun fitAspectRatioRect_squareInsideLandscapeCentersHorizontally() {
        val rect = ImageEditorMath.fitAspectRatioRect(imageAspect = 2f, targetAspect = 1f)
        assertEquals(0.25f, rect.left, 1e-5f)
        assertEquals(0.75f, rect.right, 1e-5f)
        assertEquals(0f, rect.top, 1e-5f)
        assertEquals(1f, rect.bottom, 1e-5f)
    }

    @Test
    fun fitAspectRatioRect_wideInsidePortraitCentersVertically() {
        val rect = ImageEditorMath.fitAspectRatioRect(imageAspect = 0.5f, targetAspect = 1f)
        assertEquals(0f, rect.left, 1e-5f)
        assertEquals(1f, rect.right, 1e-5f)
        assertEquals(0.25f, rect.top, 1e-5f)
        assertEquals(0.75f, rect.bottom, 1e-5f)
    }

    @Test
    fun history_undoRedoAndCommitClearRedoStack() {
        var history = ImageEditorHistory()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        val step1 = history.current.copy(rotationQuarterTurns = 1)
        history = history.commit(step1)
        val step2 = history.current.copy(cropRect = NormalizedRect(0.1f, 0.1f, 0.9f, 0.9f))
        history = history.commit(step2)

        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        history = history.undo()
        assertEquals(step1, history.current)
        assertTrue(history.canRedo)

        history = history.redo()
        assertEquals(step2, history.current)

        history = history.undo()
        val step3 = history.current.copy(rotationQuarterTurns = 2)
        history = history.commit(step3)
        assertFalse(history.canRedo)
        assertEquals(step3, history.current)
    }
}
