package com.shizukutrackpad.app.ui

import com.shizukutrackpad.app.shizuku.TouchContact

/** One pointer of a touchscreen event, in canvas pixels. */
data class PointerSample(val pointerId: Int, val x: Float, val y: Float)

/**
 * Turns touchscreen events on the pad canvas into virtual-touchpad frames.
 *
 * A finger becomes a touchpad contact only when it goes down inside the canvas, so a thumb on
 * the L / R click zone or the toolbar never turns into a second contact. Every contact that
 * ends (lift, cancel, or simply missing from the event) is reported once with tip = false:
 * the kernel keeps a contact down until its id is sent lifted.
 */
class TouchpadFrameTracker(
    private val maxContacts: Int = 5,
    private val contactIds: Int = 8,
    private val logicalMax: Int = 4095
) {
    private class Slot(val contactId: Int, var x: Int, var y: Int)

    private val slots = LinkedHashMap<Int, Slot>()
    private var nextContactId = 0

    val activePointerIds: Set<Int> get() = slots.keys

    /**
     * @param action MotionEvent.getActionMasked()
     * @param actionIndex MotionEvent.getActionIndex()
     * @param width canvas width in px; [height] likewise
     * @param unitsPerPx scale from canvas px to touchpad units (same on both axes)
     * @return frames to send, in order (usually one, empty when nothing changed)
     */
    fun process(
        action: Int,
        actionIndex: Int,
        pointers: List<PointerSample>,
        width: Float,
        height: Float,
        unitsPerPx: Float
    ): List<List<TouchContact>> {
        if (action == ACTION_CANCEL) return liftAll()

        // A new stream starts: anything still tracked belongs to a stream that never ended.
        val stale = if (action == ACTION_DOWN) liftAll() else emptyList()

        if ((action == ACTION_DOWN || action == ACTION_POINTER_DOWN) && actionIndex in pointers.indices) {
            val p = pointers[actionIndex]
            val inside = p.x >= 0f && p.y >= 0f && p.x <= width && p.y <= height
            if (inside && p.pointerId !in slots && slots.size < maxContacts) {
                slots[p.pointerId] = Slot(allocateContactId(), 0, 0)
            }
        }

        val liftedPointer = when (action) {
            ACTION_UP -> pointers.getOrNull(actionIndex)?.pointerId
            ACTION_POINTER_UP -> pointers.getOrNull(actionIndex)?.pointerId
            else -> null
        }

        val frame = ArrayList<TouchContact>(maxContacts)
        val present = HashSet<Int>()
        for (p in pointers) {
            val slot = slots[p.pointerId] ?: continue
            present += p.pointerId
            slot.x = (p.x * unitsPerPx).toInt().coerceIn(0, logicalMax)
            slot.y = (p.y * unitsPerPx).toInt().coerceIn(0, logicalMax)
            frame += TouchContact(slot.contactId, slot.x, slot.y, tip = p.pointerId != liftedPointer)
        }
        // Tracked fingers the event no longer carries are gone: lift them at their last spot.
        val iterator = slots.entries.iterator()
        while (iterator.hasNext()) {
            val (pointerId, slot) = iterator.next()
            val gone = pointerId !in present || pointerId == liftedPointer || action == ACTION_UP
            if (gone) {
                if (pointerId !in present) frame += TouchContact(slot.contactId, slot.x, slot.y, tip = false)
                iterator.remove()
            }
        }
        return if (frame.isEmpty()) stale else stale + listOf(frame)
    }

    /** Lifts every tracked contact (cancel, mode change, dispose). */
    fun liftAll(): List<List<TouchContact>> {
        if (slots.isEmpty()) return emptyList()
        val frame = slots.values.map { TouchContact(it.contactId, it.x, it.y, tip = false) }
        slots.clear()
        return listOf(frame)
    }

    /**
     * Lifts every possible contact id, tracked or not, to clear contacts a previous session
     * may have left down on the device. Split to respect [maxContacts] per frame.
     */
    fun resetAllContacts(): List<List<TouchContact>> {
        slots.clear()
        return (0 until contactIds)
            .map { TouchContact(it, 0, 0, tip = false) }
            .chunked(maxContacts)
    }

    private fun allocateContactId(): Int {
        val used = slots.values.mapTo(HashSet()) { it.contactId }
        // Rotate through ids so a just-lifted id is not reused at once.
        repeat(contactIds) {
            val candidate = (nextContactId + it) % contactIds
            if (candidate !in used) {
                nextContactId = (candidate + 1) % contactIds
                return candidate
            }
        }
        return 0
    }

    companion object {
        // MotionEvent action constants, duplicated so this class stays JVM-testable.
        const val ACTION_DOWN = 0
        const val ACTION_UP = 1
        const val ACTION_MOVE = 2
        const val ACTION_CANCEL = 3
        const val ACTION_POINTER_DOWN = 5
        const val ACTION_POINTER_UP = 6
    }
}
