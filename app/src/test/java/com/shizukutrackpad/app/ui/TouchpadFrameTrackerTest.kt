package com.shizukutrackpad.app.ui

import com.shizukutrackpad.app.shizuku.TouchContact
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_CANCEL
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_DOWN
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_MOVE
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_POINTER_DOWN
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_POINTER_UP
import com.shizukutrackpad.app.ui.TouchpadFrameTracker.Companion.ACTION_UP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchpadFrameTrackerTest {

    private val w = 1000f
    private val h = 1500f

    private fun TouchpadFrameTracker.ev(action: Int, index: Int, vararg p: PointerSample) =
        process(action, index, p.toList(), w, h, unitsPerPx = 1f)

    private fun pt(id: Int, x: Float, y: Float) = PointerSample(id, x, y)

    @Test
    fun singleFingerDownMoveUp() {
        val t = TouchpadFrameTracker()
        val down = t.ev(ACTION_DOWN, 0, pt(7, 10f, 20f))
        assertEquals(listOf(listOf(TouchContact(0, 10, 20, true))), down)
        val move = t.ev(ACTION_MOVE, 0, pt(7, 15f, 25f))
        assertEquals(listOf(listOf(TouchContact(0, 15, 25, true))), move)
        val up = t.ev(ACTION_UP, 0, pt(7, 15f, 25f))
        assertEquals(listOf(listOf(TouchContact(0, 15, 25, false))), up)
        assertTrue(t.activePointerIds.isEmpty())
    }

    @Test
    fun cancelLiftsEveryContact() {
        val t = TouchpadFrameTracker()
        t.ev(ACTION_DOWN, 0, pt(1, 10f, 10f))
        t.ev(ACTION_POINTER_DOWN, 1, pt(1, 10f, 10f), pt(2, 50f, 50f))
        val frames = t.ev(ACTION_CANCEL, 0)
        assertEquals(1, frames.size)
        assertTrue(frames[0].all { !it.tip })
        assertEquals(2, frames[0].size)
        assertTrue(t.activePointerIds.isEmpty())
    }

    @Test
    fun fingerOutsideCanvasNeverBecomesContact() {
        val t = TouchpadFrameTracker()
        // Thumb holding the click zone below the canvas
        t.ev(ACTION_DOWN, 0, pt(1, 100f, h + 40f))
        val second = t.ev(ACTION_POINTER_DOWN, 1, pt(1, 100f, h + 40f), pt(2, 300f, 300f))
        assertEquals(listOf(listOf(TouchContact(0, 300, 300, true))), second)
        val move = t.ev(ACTION_MOVE, 0, pt(1, 100f, h + 40f), pt(2, 320f, 310f))
        assertEquals(1, move.single().size)
    }

    @Test
    fun pointerUpLiftsOnlyThatFinger() {
        val t = TouchpadFrameTracker()
        t.ev(ACTION_DOWN, 0, pt(1, 10f, 10f))
        t.ev(ACTION_POINTER_DOWN, 1, pt(1, 10f, 10f), pt(2, 50f, 50f))
        val frame = t.ev(ACTION_POINTER_UP, 0, pt(1, 11f, 11f), pt(2, 51f, 51f)).single()
        assertEquals(TouchContact(0, 11, 11, false), frame.first { it.id == 0 })
        assertEquals(TouchContact(1, 51, 51, true), frame.first { it.id == 1 })
        assertEquals(setOf(2), t.activePointerIds)
    }

    @Test
    fun missingPointerIsLiftedAtLastPosition() {
        val t = TouchpadFrameTracker()
        t.ev(ACTION_DOWN, 0, pt(1, 10f, 10f))
        t.ev(ACTION_POINTER_DOWN, 1, pt(1, 10f, 10f), pt(2, 50f, 60f))
        val frame = t.ev(ACTION_MOVE, 0, pt(1, 12f, 12f)).single()
        assertTrue(TouchContact(1, 50, 60, false) in frame)
        assertTrue(TouchContact(0, 12, 12, true) in frame)
    }

    @Test
    fun newStreamLiftsStaleContactsFirst() {
        val t = TouchpadFrameTracker()
        t.ev(ACTION_DOWN, 0, pt(1, 10f, 10f))
        // The UP never arrived; a fresh DOWN starts a new stream
        val frames = t.ev(ACTION_DOWN, 0, pt(5, 40f, 40f))
        assertEquals(2, frames.size)
        assertEquals(listOf(TouchContact(0, 10, 10, false)), frames[0])
        assertEquals(1, frames[1].size)
        assertTrue(frames[1][0].tip)
    }

    @Test
    fun resetCoversEveryContactIdWithinFrameLimit() {
        val frames = TouchpadFrameTracker().resetAllContacts()
        assertEquals((0 until 8).toList(), frames.flatten().map { it.id })
        assertTrue(frames.all { it.size <= 5 && it.none { c -> c.tip } })
    }

    @Test
    fun coordinatesClampToLogicalRange() {
        val t = TouchpadFrameTracker(logicalMax = 100)
        val frame = t.process(ACTION_DOWN, 0, listOf(pt(1, 0f, 0f)), w, h, unitsPerPx = 1f).single()
        assertEquals(0, frame[0].x)
        val moved = t.process(ACTION_MOVE, 0, listOf(pt(1, 900f, -5f)), w, h, unitsPerPx = 1f).single()
        assertEquals(100, moved[0].x)
        assertEquals(0, moved[0].y)
    }
}
